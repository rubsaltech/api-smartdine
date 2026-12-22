package com.rubsaltech.smartdine.order.service;

import com.rubsaltech.smartdine.common.exception.BadRequestException;
import com.rubsaltech.smartdine.common.exception.ConflictException;
import com.rubsaltech.smartdine.common.exception.NotFoundException;
import com.rubsaltech.smartdine.events.EventType;
import com.rubsaltech.smartdine.events.service.EventRecorder;
import com.rubsaltech.smartdine.kitchen.KitchenTicket;
import com.rubsaltech.smartdine.kitchen.KitchenTicketStatus;
import com.rubsaltech.smartdine.kitchen.repository.KitchenTicketRepository;
import com.rubsaltech.smartdine.menu.modifier.ProductModifierConfig;
import com.rubsaltech.smartdine.menu.modifier.ProductModifierResolver;
import com.rubsaltech.smartdine.menu.Product;
import com.rubsaltech.smartdine.menu.ProductBranchSetting;
import com.rubsaltech.smartdine.menu.SalesChannel;
import com.rubsaltech.smartdine.menu.repository.ModifierOptionRepository;
import com.rubsaltech.smartdine.menu.repository.ProductBranchSettingRepository;
import com.rubsaltech.smartdine.menu.repository.ProductRepository;
import com.rubsaltech.smartdine.order.DeliveryDetails;
import com.rubsaltech.smartdine.order.DeliveryStatus;
import com.rubsaltech.smartdine.order.DeliveryZone;
import com.rubsaltech.smartdine.order.FulfillmentType;
import com.rubsaltech.smartdine.order.Order;
import com.rubsaltech.smartdine.order.OrderItem;
import com.rubsaltech.smartdine.order.OrderItemModifier;
import com.rubsaltech.smartdine.order.OrderSource;
import com.rubsaltech.smartdine.order.OrderStatus;
import com.rubsaltech.smartdine.order.PaymentStatus;
import com.rubsaltech.smartdine.order.PreparationStatus;
import com.rubsaltech.smartdine.order.dto.CreateOrderRequest;
import com.rubsaltech.smartdine.order.dto.DeliveryInfoRequest;
import com.rubsaltech.smartdine.order.dto.OrderItemRequest;
import com.rubsaltech.smartdine.order.dto.OrderTrackingView;
import com.rubsaltech.smartdine.order.repository.DeliveryDetailsRepository;
import com.rubsaltech.smartdine.order.repository.DeliveryZoneRepository;
import com.rubsaltech.smartdine.order.repository.OrderItemModifierRepository;
import com.rubsaltech.smartdine.order.repository.OrderItemRepository;
import com.rubsaltech.smartdine.order.repository.OrderRepository;
import com.rubsaltech.smartdine.platform.Branch;
import com.rubsaltech.smartdine.platform.OnlineOrderingSettings;
import com.rubsaltech.smartdine.platform.repository.BranchRepository;
import com.rubsaltech.smartdine.pos.RestaurantTable;
import com.rubsaltech.smartdine.pos.Shift;
import com.rubsaltech.smartdine.pos.ShiftStatus;
import com.rubsaltech.smartdine.pos.repository.RestaurantTableRepository;
import com.rubsaltech.smartdine.pos.repository.ShiftRepository;
import com.rubsaltech.smartdine.security.AuthenticatedPrincipal;
import com.rubsaltech.smartdine.security.CurrentUser;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Order creation, acceptance/rejection, firing to the kitchen and voids.
 * Payment/refund recording lives in {@code payment.service.PaymentService}.
 * Fired items are grouped into one kitchen ticket per station (printed on that station's printer).
 */
@Service
public class OrderService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderItemModifierRepository orderItemModifierRepository;
    private final ProductRepository productRepository;
    private final ProductBranchSettingRepository productBranchSettingRepository;
    private final ProductModifierResolver productModifierResolver;
    private final ModifierOptionRepository modifierOptionRepository;
    private final BranchRepository branchRepository;
    private final RestaurantTableRepository restaurantTableRepository;
    private final DeliveryZoneRepository deliveryZoneRepository;
    private final DeliveryDetailsRepository deliveryDetailsRepository;
    private final KitchenTicketRepository kitchenTicketRepository;
    private final ShiftRepository shiftRepository;
    private final EventRecorder eventRecorder;
    private final com.rubsaltech.smartdine.menu.repository.ComboSlotRepository comboSlotRepository;
    private final com.rubsaltech.smartdine.menu.repository.ComboSlotOptionRepository comboSlotOptionRepository;

    public OrderService(OrderRepository orderRepository, OrderItemRepository orderItemRepository,
                         OrderItemModifierRepository orderItemModifierRepository, ProductRepository productRepository,
                         ProductBranchSettingRepository productBranchSettingRepository,
                         ProductModifierResolver productModifierResolver,
                         ModifierOptionRepository modifierOptionRepository, BranchRepository branchRepository,
                         RestaurantTableRepository restaurantTableRepository,
                         DeliveryZoneRepository deliveryZoneRepository,
                         DeliveryDetailsRepository deliveryDetailsRepository,
                         KitchenTicketRepository kitchenTicketRepository, ShiftRepository shiftRepository,
                         EventRecorder eventRecorder,
                         com.rubsaltech.smartdine.menu.repository.ComboSlotRepository comboSlotRepository,
                         com.rubsaltech.smartdine.menu.repository.ComboSlotOptionRepository comboSlotOptionRepository) {
        this.comboSlotRepository = comboSlotRepository;
        this.comboSlotOptionRepository = comboSlotOptionRepository;
        this.shiftRepository = shiftRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.orderItemModifierRepository = orderItemModifierRepository;
        this.productRepository = productRepository;
        this.productBranchSettingRepository = productBranchSettingRepository;
        this.productModifierResolver = productModifierResolver;
        this.modifierOptionRepository = modifierOptionRepository;
        this.branchRepository = branchRepository;
        this.restaurantTableRepository = restaurantTableRepository;
        this.deliveryZoneRepository = deliveryZoneRepository;
        this.deliveryDetailsRepository = deliveryDetailsRepository;
        this.kitchenTicketRepository = kitchenTicketRepository;
        this.eventRecorder = eventRecorder;
    }

    @Transactional
    public Order create(CreateOrderRequest request) {
        if (request.idempotencyKey() != null) {
            var existing = orderRepository.findByIdempotencyKey(request.idempotencyKey());
            if (existing.isPresent()) {
                return existing.get();
            }
        }

        Branch branch = branchRepository.findById(request.branchId())
                .orElseThrow(() -> new NotFoundException("Branch not found"));

        if (branch.getStatus() != com.rubsaltech.smartdine.platform.BranchStatus.OPEN) {
            throw new BadRequestException("This branch is not taking orders right now");
        }

        Map<String, Object> online = request.source() == OrderSource.ONLINE
                ? OnlineOrderingSettings.effective(branch) : null;
        if (online != null) {
            requireOnlineOrderingOpen(branch, online, request.fulfillmentType());
        }

        if (request.fulfillmentType() == FulfillmentType.DINE_IN && request.tableId() == null) {
            throw new BadRequestException("A table is required for dine-in orders");
        }
        if (request.fulfillmentType() == FulfillmentType.DELIVERY && request.delivery() == null) {
            throw new BadRequestException("Delivery details are required for delivery orders");
        }

        RestaurantTable table = null;
        if (request.tableId() != null) {
            table = restaurantTableRepository.findById(request.tableId())
                    .filter(RestaurantTable::isActive)
                    .orElseThrow(() -> new NotFoundException("Table not found"));
        }

        LocalDate businessDate = LocalDate.now(ZoneId.of(branch.getTimezone()));

        Order order = new Order();
        order.setBranch(branch);
        order.setBusinessDate(businessDate);
        order.setSource(request.source());
        order.setFulfillmentType(request.fulfillmentType());
        order.setTable(table);
        order.setCustomerName(request.customerName());
        order.setCustomerPhone(request.customerPhone());
        order.setCustomerEmail(request.customerEmail());
        order.setIdempotencyKey(request.idempotencyKey());
        order.setCurrency(branch.getCurrency());
        order.setStatus(request.source() == OrderSource.ONLINE ? OrderStatus.PENDING_ACCEPTANCE : OrderStatus.OPEN);
        order.setToken(generateUniqueToken(branch.getId(), businessDate));
        order.setReference(generateReference(branch.getTenantId()));
        order.setShift(resolveOpenShift(branch.getId(), request.source()));
        order = orderRepository.save(order);

        SalesChannel channel = channelFor(request.source());
        List<OrderItem> items = new ArrayList<>();
        for (OrderItemRequest itemRequest : request.items()) {
            items.add(buildOrderItem(order, itemRequest, channel));
        }

        recomputeTotals(order);
        order = orderRepository.save(order);

        if (online != null && request.fulfillmentType() == FulfillmentType.DELIVERY) {
            long minimum = OnlineOrderingSettings.number(online, "minimumOrderMinor");
            if (menuPriceTotal(order) < minimum) {
                throw new BadRequestException("Minimum order for delivery is "
                        + String.format(java.util.Locale.ROOT, "%.2f", minimum / 100.0) + " " + order.getCurrency());
            }
        }

        if (request.fulfillmentType() == FulfillmentType.DELIVERY) {
            createDeliveryDetails(order, request.delivery());
        }

        eventRecorder.emit("Order", order.getId(), EventType.ORDER_CREATED, branch.getId(),
                Map.of("source", request.source().name(), "totalMinor", order.getTotalMinor(),
                        "fulfillmentType", order.getFulfillmentType().name(),
                        "token", order.getToken() == null ? "" : order.getToken(),
                        "currency", order.getCurrency() == null ? "" : order.getCurrency()));
        eventRecorder.audit("ORDER_CREATED", "Order", order.getId(), branch.getId(), null, Map.of());

        // BO-11 auto-accept: confirm and send to the kitchen straight away, like a staff accept.
        if (online != null && OnlineOrderingSettings.bool(online, "autoAccept")) {
            order.setStatus(OrderStatus.CONFIRMED);
            order.setAcceptedAt(Instant.now());
            order = orderRepository.save(order);
            eventRecorder.emit("Order", order.getId(), EventType.ORDER_ACCEPTED, branch.getId(), Map.of("auto", true));
            eventRecorder.audit("ORDER_ACCEPTED", "Order", order.getId(), branch.getId(), "auto-accept", Map.of());
            fireAllUnfired(order);
        }

        return order;
    }

    /** BO-11: online orders respect the branch's online-ordering switch, fulfilment options and hours. */
    private void requireOnlineOrderingOpen(Branch branch, Map<String, Object> online, FulfillmentType type) {
        String closedMessage = OnlineOrderingSettings.message(online, "closed",
                "This restaurant is not accepting online orders right now");
        if (!OnlineOrderingSettings.bool(online, "enabled")) {
            throw new BadRequestException(closedMessage);
        }
        if (type == FulfillmentType.TAKEAWAY && !OnlineOrderingSettings.bool(online, "pickupEnabled")) {
            throw new BadRequestException("Pickup is not available for online orders");
        }
        if (type == FulfillmentType.DELIVERY && !OnlineOrderingSettings.bool(online, "deliveryEnabled")) {
            throw new BadRequestException("Delivery is not available for online orders");
        }
        if (!OnlineOrderingSettings.isOpenAt(online, branch.getTimezone(), java.time.ZonedDateTime.now())) {
            throw new BadRequestException(closedMessage);
        }
    }

    /** POS-04: add a round to a table that's already open, without touching items already fired. */
    @PreAuthorize("hasAnyRole('CASHIER_WAITER','MANAGER','OWNER')")
    @Transactional
    public Order addItems(UUID orderId, List<OrderItemRequest> itemRequests) {
        Order order = getForUpdate(orderId);
        if (order.getStatus() != OrderStatus.OPEN && order.getStatus() != OrderStatus.CONFIRMED) {
            throw new ConflictException("Cannot add items to an order in this state");
        }

        SalesChannel channel = channelFor(order.getSource());
        for (OrderItemRequest itemRequest : itemRequests) {
            buildOrderItem(order, itemRequest, channel);
        }

        recomputeTotals(order);
        order = orderRepository.save(order);

        eventRecorder.audit("ORDER_ITEMS_ADDED", "Order", order.getId(), order.getBranch().getId(), null,
                Map.of("addedCount", itemRequests.size()));
        return order;
    }

    private OrderItem buildOrderItem(Order order, OrderItemRequest request, SalesChannel channel) {
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new NotFoundException("Product not found"));
        ProductBranchSetting setting = productBranchSettingRepository
                .findByBranchIdAndProductId(order.getBranch().getId(), product.getId())
                .orElseThrow(() -> new BadRequestException("Product not available at this branch: " + product.getName()));

        if (setting.isSoldOut()) {
            throw new BadRequestException("Product is sold out: " + product.getName());
        }
        if (!channelEnabled(setting, channel)) {
            throw new BadRequestException("Product not available on this channel: " + product.getName());
        }

        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setBranch(order.getBranch());
        item.setProduct(product);
        item.setProductNameSnapshot(product.getName());
        item.setUnitPriceMinorSnapshot(setting.getPriceMinor());
        item.setTaxRateBpsSnapshot(setting.getTaxRateBps());
        item.setTaxInclusive(product.isTaxInclusive());
        item.setQuantity(request.quantity());
        item.setNotes(request.notes());
        item.setStation(product.getDefaultStation());
        item = orderItemRepository.save(item);

        attachModifiers(item, product, request.modifierOptionIds() != null ? request.modifierOptionIds() : List.of());

        if (product.isCombo()) {
            addComboChildren(order, item, product, request);
        } else if (request.comboSelections() != null && !request.comboSelections().isEmpty()) {
            throw new BadRequestException("'" + product.getName() + "' is not a combo");
        }
        return item;
    }

    /**
     * The products chosen inside a combo become child lines: they go to their own kitchen stations and
     * carry only their upcharge (at the combo's tax rate) plus their own options (e.g. the burger's
     * "Extra Queso", checked against that product's modifier rules); the combo line carries the combo price.
     */
    private void addComboChildren(Order order, OrderItem parent, Product combo, OrderItemRequest request) {
        List<ComboPlan.Slot> slots = comboSlotRepository.findAllByComboProductIdOrderBySortOrderAsc(combo.getId()).stream()
                .map(s -> {
                    Map<UUID, Long> upcharges = new java.util.LinkedHashMap<>();
                    comboSlotOptionRepository.findAllBySlotIdOrderBySortOrderAsc(s.getId())
                            .forEach(o -> upcharges.put(o.getProduct().getId(), o.getUpchargeMinor()));
                    return new ComboPlan.Slot(s.getId(), s.getName(), s.getQuantity(), upcharges);
                })
                .toList();
        for (ComboPlan.Line line : ComboPlan.resolve(combo.getName(), slots, request.comboSelections())) {
            Product component = productRepository.findById(line.productId())
                    .orElseThrow(() -> new NotFoundException("Product not found"));
            ProductBranchSetting componentSetting = productBranchSettingRepository
                    .findByBranchIdAndProductId(order.getBranch().getId(), component.getId())
                    .orElseThrow(() -> new BadRequestException(component.getName() + " is not available at this branch"));
            if (componentSetting.isSoldOut()) {
                throw new BadRequestException(component.getName() + " is sold out - choose something else for '"
                        + line.slotName() + "'");
            }
            OrderItem child = new OrderItem();
            child.setOrder(order);
            child.setBranch(order.getBranch());
            child.setProduct(component);
            child.setProductNameSnapshot(component.getName());
            child.setUnitPriceMinorSnapshot(line.upchargeMinor());
            child.setTaxRateBpsSnapshot(parent.getTaxRateBpsSnapshot());
            child.setTaxInclusive(parent.isTaxInclusive());
            child.setQuantity(line.quantity() * parent.getQuantity());
            child.setStation(component.getDefaultStation());
            child.setParentItem(parent);
            child.setComboSlotName(line.slotName());
            orderItemRepository.save(child);
            try {
                attachModifiers(child, component, line.modifierOptionIds());
            } catch (BadRequestException e) {
                throw new BadRequestException(component.getName() + " (" + line.slotName() + "): " + e.getMessage());
            }
        }
    }

    /**
     * Validates the selection against the product's effective modifier setup (limits, product
     * overrides, EXCLUDES/REQUIRES rules) and snapshots the product-specific option prices.
     */
    private void attachModifiers(OrderItem item, Product product, List<UUID> selectedOptionIds) {
        ProductModifierConfig config = productModifierResolver.resolve(product.getId());
        for (ProductModifierConfig.Option option : config.validateSelection(selectedOptionIds)) {
            OrderItemModifier modifier = new OrderItemModifier();
            modifier.setOrderItem(item);
            modifier.setModifierOption(modifierOptionRepository.getReferenceById(option.id()));
            modifier.setNameSnapshot(option.name());
            modifier.setPriceDeltaMinorSnapshot(option.priceDeltaMinor());
            orderItemModifierRepository.save(modifier);
        }
    }

    private void createDeliveryDetails(Order order, DeliveryInfoRequest info) {
        List<DeliveryZone> zones = deliveryZoneRepository.findAllByBranchIdAndActiveTrue(order.getBranch().getId());
        String postalCode = info.postalCode() == null || info.postalCode().isBlank() ? null : info.postalCode().trim();
        DeliveryZone matchedZone = zones.stream()
                .filter(z -> postalCode != null && z.getPostalCodes().contains(postalCode))
                .findFirst()
                .orElse(null);
        if (!zones.isEmpty() && matchedZone == null) {
            throw new BadRequestException("Address is outside the delivery zone");
        }
        if (matchedZone != null && menuPriceTotal(order) < matchedZone.getMinimumOrderMinor()) {
            throw new BadRequestException("Order does not meet the minimum for delivery");
        }

        DeliveryDetails details = new DeliveryDetails();
        details.setBranch(order.getBranch());
        details.setOrder(order);
        details.setDeliveryZone(matchedZone);
        details.setAddress(info.address().trim());
        details.setContactName(info.contactName().trim());
        details.setContactPhone(info.contactPhone().trim());
        details.setPostalCode(postalCode);
        details.setNotes(info.notes() == null || info.notes().isBlank() ? null : info.notes().trim());
        details.setFeeMinor(matchedZone != null ? matchedZone.getFeeMinor() : 0L);
        details.setStatus(DeliveryStatus.PENDING);
        deliveryDetailsRepository.save(details);
    }

    @PreAuthorize("hasAnyRole('CASHIER_WAITER','MANAGER','OWNER')")
    @Transactional
    public Order accept(UUID orderId) {
        Order order = getForUpdate(orderId);
        if (order.getStatus() != OrderStatus.PENDING_ACCEPTANCE) {
            throw new ConflictException("Only a pending order can be accepted");
        }
        order.setStatus(OrderStatus.CONFIRMED);
        order.setAcceptedAt(Instant.now());
        order = orderRepository.save(order);

        eventRecorder.emit("Order", order.getId(), EventType.ORDER_ACCEPTED, order.getBranch().getId(), Map.of());
        eventRecorder.audit("ORDER_ACCEPTED", "Order", order.getId(), order.getBranch().getId(), null, Map.of());

        fireAllUnfired(order);
        return order;
    }

    @PreAuthorize("hasAnyRole('CASHIER_WAITER','MANAGER','OWNER')")
    @Transactional
    public Order reject(UUID orderId, String reason) {
        Order order = getForUpdate(orderId);
        if (order.getStatus() != OrderStatus.PENDING_ACCEPTANCE) {
            throw new ConflictException("Only a pending order can be rejected");
        }
        order.setStatus(OrderStatus.REJECTED);
        order.setRejectedAt(Instant.now());
        order.setRejectionReason(reason);
        order = orderRepository.save(order);

        eventRecorder.emit("Order", order.getId(), EventType.ORDER_REJECTED, order.getBranch().getId(), Map.of("reason", reason));
        eventRecorder.audit("ORDER_REJECTED", "Order", order.getId(), order.getBranch().getId(), reason, Map.of());
        return order;
    }

    @PreAuthorize("hasAnyRole('CASHIER_WAITER','MANAGER','OWNER','DEVICE')")
    @Transactional
    public Order fire(UUID orderId, List<UUID> itemIds) {
        Order order = getForUpdate(orderId);
        if (order.getSource() == OrderSource.KIOSK && order.getPaymentStatus() != PaymentStatus.PAID) {
            throw new ConflictException("Kiosk orders can only fire after payment is approved");
        }
        if (order.getStatus() != OrderStatus.OPEN && order.getStatus() != OrderStatus.CONFIRMED) {
            throw new ConflictException("Order is not in a state that can fire items");
        }

        List<OrderItem> candidates = orderItemRepository.findAllByOrderId(orderId).stream()
                .filter(i -> i.getPreparationStatus() == PreparationStatus.NOT_FIRED && !i.isVoided())
                .filter(i -> itemIds == null || itemIds.isEmpty() || itemIds.contains(i.getId())
                        || (i.getParentItem() != null && itemIds.contains(i.getParentItem().getId())))
                .toList();
        List<OrderItem> withHeaders = new ArrayList<>(candidates);
        candidates.stream().map(OrderItem::getParentItem).filter(java.util.Objects::nonNull)
                .filter(p -> p.getPreparationStatus() == PreparationStatus.NOT_FIRED && !withHeaders.contains(p))
                .distinct().forEach(withHeaders::add);
        candidates = withHeaders;
        if (candidates.isEmpty()) {
            throw new ConflictException("No unfired items to send to the kitchen");
        }

        fireItems(order, candidates);

        if (order.getStatus() == OrderStatus.OPEN) {
            order.setStatus(OrderStatus.CONFIRMED);
        }
        return orderRepository.save(order);
    }

    private void fireAllUnfired(Order order) {
        List<OrderItem> candidates = orderItemRepository.findAllByOrderId(order.getId()).stream()
                .filter(i -> i.getPreparationStatus() == PreparationStatus.NOT_FIRED && !i.isVoided())
                .toList();
        if (!candidates.isEmpty()) {
            fireItems(order, candidates);
        }
    }

    private void fireItems(Order order, List<OrderItem> items) {
        int nextRound = orderItemRepository.findAllByOrderId(order.getId()).stream()
                .mapToInt(OrderItem::getRoundNumber).max().orElse(0) + 1;

        Map<String, List<OrderItem>> byStation = new HashMap<>();
        for (OrderItem item : items) {
            if (item.isComboHeader()) {
                // the combo's own line is prepared through its children; it follows their status
                item.setRoundNumber(nextRound);
                item.setPreparationStatus(PreparationStatus.PENDING);
                item.setFiredAt(Instant.now());
                orderItemRepository.save(item);
                continue;
            }
            byStation.computeIfAbsent(item.getStation(), k -> new ArrayList<>()).add(item);
        }

        for (Map.Entry<String, List<OrderItem>> entry : byStation.entrySet()) {
            KitchenTicket ticket = new KitchenTicket();
            ticket.setBranch(order.getBranch());
            ticket.setOrder(order);
            ticket.setStation(entry.getKey());
            ticket.setRoundNumber(nextRound);
            ticket.setStatus(KitchenTicketStatus.PENDING);
            ticket.setFiredAt(Instant.now());
            ticket = kitchenTicketRepository.save(ticket);

            for (OrderItem item : entry.getValue()) {
                item.setKitchenTicket(ticket);
                item.setRoundNumber(nextRound);
                item.setPreparationStatus(PreparationStatus.PENDING);
                item.setFiredAt(Instant.now());
                orderItemRepository.save(item);
            }
        }

        eventRecorder.emit("Order", order.getId(), EventType.ITEMS_FIRED, order.getBranch().getId(),
                Map.of("itemCount", items.size(), "round", nextRound));
    }

    @PreAuthorize("hasAnyRole('CASHIER_WAITER','MANAGER','OWNER')")
    @Transactional
    public Order voidItem(UUID orderId, UUID itemId, String reason) {
        Order order = getForUpdate(orderId);
        OrderItem item = orderItemRepository.findById(itemId)
                .orElseThrow(() -> new NotFoundException("Order item not found"));
        if (!item.getOrder().getId().equals(orderId)) {
            throw new BadRequestException("Item does not belong to this order");
        }
        if (item.isVoided()) {
            throw new ConflictException("Item is already voided");
        }
        if (item.getParentItem() != null) {
            throw new BadRequestException("'" + item.getProductNameSnapshot() + "' is part of a combo - void the combo '"
                    + item.getParentItem().getProductNameSnapshot() + "' instead");
        }

        AuthenticatedPrincipal principal = CurrentUser.get();
        item.setVoided(true);
        item.setVoidReason(reason);
        item.setVoidedAt(Instant.now());
        orderItemRepository.save(item);
        if (item.isComboHeader()) {
            for (OrderItem child : orderItemRepository.findAllByOrderId(orderId)) {
                if (child.getParentItem() != null && child.getParentItem().getId().equals(itemId) && !child.isVoided()) {
                    child.setVoided(true);
                    child.setVoidReason(reason);
                    child.setVoidedAt(Instant.now());
                    orderItemRepository.save(child);
                }
            }
        }

        recomputeTotals(order);
        orderRepository.save(order);

        boolean wasFired = item.getPreparationStatus() != PreparationStatus.NOT_FIRED;
        if (wasFired) {
            eventRecorder.emit("Order", order.getId(), EventType.ITEM_VOIDED, order.getBranch().getId(),
                    Map.of("itemId", itemId.toString(), "reason", reason));
        }
        eventRecorder.audit("ITEM_VOIDED", "OrderItem", itemId, order.getBranch().getId(), reason,
                Map.of("wasFired", wasFired, "approver", principal.userId() != null ? principal.userId().toString() : "device"));

        return order;
    }

    @PreAuthorize("hasAnyRole('MANAGER','OWNER','CASHIER_WAITER')")
    @Transactional
    public Order cancel(UUID orderId, String reason) {
        Order order = getForUpdate(orderId);
        if (!order.getStatus().canTransitionTo(OrderStatus.CANCELLED)) {
            throw new ConflictException("Order cannot be cancelled from its current state");
        }
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(Instant.now());
        order = orderRepository.save(order);

        eventRecorder.audit("ORDER_CANCELLED", "Order", order.getId(), order.getBranch().getId(), reason, Map.of());
        return order;
    }

    @Transactional
    public Order complete(UUID orderId) {
        Order order = getForUpdate(orderId);
        if (!order.getStatus().canTransitionTo(OrderStatus.COMPLETED)) {
            throw new ConflictException("Order cannot be completed from its current state");
        }
        boolean settled = order.getPaymentStatus() == PaymentStatus.PAID
                || order.getPaymentStatus() == PaymentStatus.PARTIALLY_REFUNDED
                || order.getPaymentStatus() == PaymentStatus.REFUNDED;
        if (!settled) {
            throw new ConflictException("Order must be settled before it can be completed");
        }

        order.setStatus(OrderStatus.COMPLETED);
        order.setCompletedAt(Instant.now());
        order = orderRepository.save(order);

        eventRecorder.emit("Order", order.getId(), EventType.ORDER_COMPLETED, order.getBranch().getId(), Map.of());
        return order;
    }

    @Transactional(readOnly = true)
    public Order get(UUID orderId) {
        return getForUpdate(orderId);
    }

    @Transactional(readOnly = true)
    public OrderTrackingView trackPublic(UUID orderId, String phone) {
        Order order = getForUpdate(orderId);
        if (!samePhone(order.getCustomerPhone(), phone)) {
            throw new NotFoundException("Order not found");
        }
        return trackingView(order);
    }

    /**
     * WEB-10: the customer tracks with the reference from their confirmation ("SD-10458", or just
     * "10458") plus the phone number they ordered with. Either one wrong gives the same "not found".
     */
    @Transactional(readOnly = true)
    public OrderTrackingView trackByReference(UUID tenantId, String reference, String phone) {
        String ref = reference == null ? "" : reference.trim().toUpperCase(java.util.Locale.ROOT).replaceAll("\\s", "");
        if (!ref.startsWith("SD-")) {
            ref = "SD-" + (ref.startsWith("SD") ? ref.substring(2) : ref);
        }
        Order order = orderRepository.findByTenantIdAndReference(tenantId, ref)
                .filter(o -> samePhone(o.getCustomerPhone(), phone))
                .orElseThrow(() -> new NotFoundException("No order found with that reference and phone number"));
        return trackingView(order);
    }

    /** Phones match on their digits; "+34 612 345 678" matches "612345678" (country code optional). */
    static boolean samePhone(String stored, String given) {
        String a = stored == null ? "" : stored.replaceAll("\\D", "");
        String b = given == null ? "" : given.replaceAll("\\D", "");
        if (a.isEmpty() || b.isEmpty()) {
            return false;
        }
        if (a.equals(b)) {
            return true;
        }
        String longer = a.length() >= b.length() ? a : b;
        String shorter = longer == a ? b : a;
        return shorter.length() >= 9 && longer.endsWith(shorter);
    }

    private OrderTrackingView trackingView(Order order) {
        DeliveryDetails delivery = order.getFulfillmentType() == FulfillmentType.DELIVERY
                ? deliveryDetailsRepository.findByOrderId(order.getId()).orElse(null)
                : null;
        List<OrderItem> all = orderItemRepository.findAllByOrderId(order.getId()).stream()
                .filter(i -> !i.isVoided())
                .sorted(java.util.Comparator.comparing(OrderItem::getCreatedAt, java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder())))
                .toList();
        // kitchen progress is measured on what the kitchen actually makes (combo lines are made through their parts)
        List<OrderItem> made = all.stream().filter(i -> !i.isComboHeader()).toList();
        Instant preparingAt = made.stream().map(OrderItem::getFiredAt).filter(java.util.Objects::nonNull)
                .min(java.util.Comparator.naturalOrder()).orElse(null);
        boolean allReady = !made.isEmpty() && made.stream().allMatch(i ->
                i.getPreparationStatus() == PreparationStatus.READY || i.getPreparationStatus() == PreparationStatus.SERVED);
        Instant readyAt = allReady
                ? made.stream().map(i -> i.getReadyAt() != null ? i.getReadyAt() : i.getServedAt())
                        .filter(java.util.Objects::nonNull).max(java.util.Comparator.naturalOrder()).orElse(Instant.now())
                : null;

        List<OrderTrackingView.Line> lines = new ArrayList<>();
        for (OrderItem item : all) {
            if (item.getParentItem() != null) {
                continue;
            }
            List<String> details = new ArrayList<>(orderItemModifierRepository.findAllByOrderItemId(item.getId()).stream()
                    .map(OrderItemModifier::getNameSnapshot).toList());
            for (OrderItem part : all) {
                if (part.getParentItem() != null && part.getParentItem().getId().equals(item.getId())) {
                    int each = Math.max(1, part.getQuantity() / Math.max(1, item.getQuantity()));
                    List<String> mods = orderItemModifierRepository.findAllByOrderItemId(part.getId()).stream()
                            .map(OrderItemModifier::getNameSnapshot).toList();
                    details.add((each > 1 ? each + " × " : "") + part.getProductNameSnapshot()
                            + (mods.isEmpty() ? "" : " (" + String.join(", ", mods) + ")"));
                }
            }
            if (item.getNotes() != null && !item.getNotes().isBlank()) {
                details.add("\u201c" + item.getNotes() + "\u201d");
            }
            lines.add(new OrderTrackingView.Line(item.getProductNameSnapshot(), item.getQuantity(), details));
        }

        String eta;
        if (delivery != null && delivery.getDeliveryZone() != null) {
            int m = delivery.getDeliveryZone().getEtaMinutes();
            eta = m + "-" + (m + 10);
        } else {
            Object prep = OnlineOrderingSettings.effective(order.getBranch()).get("prepTime");
            eta = prep == null ? null : String.valueOf(prep);
        }
        return new OrderTrackingView(
                order.getReference(), order.getStatus(), order.getFulfillmentType(), order.getRejectionReason(),
                order.getAcceptedAt(), order.getRejectedAt(), order.getCompletedAt(),
                delivery != null ? delivery.getStatus() : null,
                order.getId(), order.getBranch().getName(), order.getCreatedAt(), preparingAt, readyAt,
                delivery != null ? delivery.getDispatchedAt() : null,
                delivery != null ? delivery.getDeliveredAt() : null,
                order.getCancelledAt(),
                order.getSubtotalMinor(), order.getTaxMinor(), order.getTotalMinor(),
                delivery != null && delivery.getFeeMinor() != null ? delivery.getFeeMinor() : 0L,
                order.getCurrency(), order.getPaymentStatus(), eta,
                delivery != null ? delivery.getAddress() : null, lines);
    }

    @Transactional(readOnly = true)
    public List<Order> search(UUID branchId, OrderStatus status, OrderSource source, FulfillmentType fulfillmentType) {
        return search(branchId, null, null, status, source, fulfillmentType, null);
    }

    /**
     * BO-09: order monitoring. branchId null = every branch of the tenant (narrowed to the caller's
     * own branch for branch-scoped staff); from/to filter on business date (inclusive).
     */
    @Transactional(readOnly = true)
    public List<Order> search(UUID branchId, LocalDate from, LocalDate to, OrderStatus status, OrderSource source,
                              FulfillmentType fulfillmentType, Integer limit) {
        UUID scoped = com.rubsaltech.smartdine.security.CurrentUser.get().branchId();
        if (scoped != null) {
            if (branchId != null && !branchId.equals(scoped)) {
                throw new com.rubsaltech.smartdine.common.exception.ForbiddenException("Not permitted for this branch");
            }
            branchId = scoped;
        }
        // Every filter runs in the database (screens poll this every few seconds; loading the whole
        // order history and filtering in memory made each poll slower as orders piled up).
        final UUID branch = branchId;
        org.springframework.data.jpa.domain.Specification<Order> spec = (root, query, cb) -> {
            List<jakarta.persistence.criteria.Predicate> where = new ArrayList<>();
            if (branch != null) where.add(cb.equal(root.get("branch").get("id"), branch));
            if (from != null) where.add(cb.greaterThanOrEqualTo(root.get("businessDate"), from));
            if (to != null) where.add(cb.lessThanOrEqualTo(root.get("businessDate"), to));
            if (status != null) where.add(cb.equal(root.get("status"), status));
            if (source != null) where.add(cb.equal(root.get("source"), source));
            if (fulfillmentType != null) where.add(cb.equal(root.get("fulfillmentType"), fulfillmentType));
            return cb.and(where.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
        org.springframework.data.domain.Sort newestFirst = org.springframework.data.domain.Sort.by(
                org.springframework.data.domain.Sort.Direction.DESC, "createdAt");
        if (limit != null && limit > 0) {
            return orderRepository.findAll(spec, org.springframework.data.domain.PageRequest.of(0, Math.min(limit, 500), newestFirst)).getContent();
        }
        return orderRepository.findAll(spec, newestFirst);
    }

    @Transactional(readOnly = true)
    public List<OrderItem> items(UUID orderId) {
        return orderItemRepository.findAllByOrderId(orderId);
    }

    @Transactional(readOnly = true)
    public List<OrderItemModifier> modifiersFor(UUID orderItemId) {
        return orderItemModifierRepository.findAllByOrderItemId(orderItemId);
    }

    private Order getForUpdate(UUID orderId) {
        return orderRepository.findById(orderId).orElseThrow(() -> new NotFoundException("Order not found"));
    }

    /**
     * The order's value at menu prices (what the customer sees on the menu, before any tax that is
     * added on top). Delivery minimums are checked against this, so they mean the same thing whether
     * prices include tax or not.
     */
    private long menuPriceTotal(Order order) {
        long total = 0;
        for (OrderItem item : orderItemRepository.findAllByOrderId(order.getId())) {
            if (!item.isVoided()) {
                long modifiersDelta = orderItemModifierRepository.findAllByOrderItemId(item.getId()).stream()
                        .mapToLong(OrderItemModifier::getPriceDeltaMinorSnapshot).sum();
                total += (item.getUnitPriceMinorSnapshot() + modifiersDelta) * item.getQuantity();
            }
        }
        return total;
    }

    void recomputeTotals(Order order) {
        List<OrderItem> items = orderItemRepository.findAllByOrderId(order.getId());
        long subtotal = 0;
        long tax = 0;
        for (OrderItem item : items) {
            if (item.isVoided()) {
                continue;
            }
            long modifiersDelta = orderItemModifierRepository.findAllByOrderItemId(item.getId()).stream()
                    .mapToLong(OrderItemModifier::getPriceDeltaMinorSnapshot).sum();
            long lineUnit = item.getUnitPriceMinorSnapshot() + modifiersDelta;
            long lineTotal = lineUnit * item.getQuantity();
            long lineTax = TaxMath.lineTax(lineTotal, item.getTaxRateBpsSnapshot(), item.isTaxInclusive());
            // subtotal is always before tax, so subtotal + tax is what the customer pays
            subtotal += item.isTaxInclusive() ? lineTotal - lineTax : lineTotal;
            tax += lineTax;
        }
        order.setSubtotalMinor(subtotal);
        order.setTaxMinor(tax);
        order.setTotalMinor(subtotal + tax - order.getDiscountMinor());
    }

    /**
     * POS-10: staff-entered orders belong to the operator's open shift at this branch, so
     * shift close can compute expected cash from that shift's cash takings.
     */
    private Shift resolveOpenShift(UUID branchId, OrderSource source) {
        if (source != OrderSource.POS && source != OrderSource.WAITER) {
            return null;
        }
        UUID userId;
        try {
            userId = CurrentUser.get().userId();
        } catch (RuntimeException notAuthenticated) {
            return null;
        }
        if (userId == null) {
            return null;
        }
        return shiftRepository.findFirstByBranchIdAndOpenedByIdAndStatusOrderByOpenedAtDesc(
                branchId, userId, ShiftStatus.OPEN).orElse(null);
    }

    private SalesChannel channelFor(OrderSource source) {
        return switch (source) {
            case POS, WAITER -> SalesChannel.TILL;
            case KIOSK -> SalesChannel.KIOSK;
            case ONLINE -> SalesChannel.ONLINE;
        };
    }

    private boolean channelEnabled(ProductBranchSetting setting, SalesChannel channel) {
        return switch (channel) {
            case TILL -> setting.isTillEnabled();
            case KIOSK -> setting.isKioskEnabled();
            case ONLINE -> setting.isOnlineEnabled();
        };
    }

    /** "SD-" + 5 digits; switches to 7 digits in the unlikely case the 5-digit space is crowded. */
    private String generateReference(UUID tenantId) {
        for (int attempt = 0; attempt < 40; attempt++) {
            String candidate = attempt < 20
                    ? "SD-" + (10000 + RANDOM.nextInt(90000))
                    : "SD-" + (1000000 + RANDOM.nextInt(9000000));
            if (!orderRepository.existsByTenantIdAndReference(tenantId, candidate)) {
                return candidate;
            }
        }
        throw new ConflictException("Unable to allocate an order reference; try again");
    }

    private String generateUniqueToken(UUID branchId, LocalDate businessDate) {
        for (int attempt = 0; attempt < 25; attempt++) {
            String candidate = String.valueOf(100 + RANDOM.nextInt(900));
            if (!orderRepository.existsByBranchIdAndBusinessDateAndToken(branchId, businessDate, candidate)) {
                return candidate;
            }
        }
        throw new ConflictException("Unable to allocate an order token; try again");
    }
}
