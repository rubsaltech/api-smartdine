package com.rubsaltech.smartdine.order.web;

import com.rubsaltech.smartdine.common.exception.ForbiddenException;
import com.rubsaltech.smartdine.common.exception.NotFoundException;
import com.rubsaltech.smartdine.order.FulfillmentType;
import com.rubsaltech.smartdine.order.Order;
import com.rubsaltech.smartdine.order.OrderItem;
import com.rubsaltech.smartdine.order.OrderSource;
import com.rubsaltech.smartdine.order.OrderStatus;
import com.rubsaltech.smartdine.order.dto.AddItemsRequest;
import com.rubsaltech.smartdine.order.dto.CreateOrderRequest;
import com.rubsaltech.smartdine.order.dto.DeliveryDetailsResponse;
import com.rubsaltech.smartdine.order.dto.DeliveryStatusUpdateRequest;
import com.rubsaltech.smartdine.order.dto.FireItemsRequest;
import com.rubsaltech.smartdine.order.dto.OrderItemModifierResponse;
import com.rubsaltech.smartdine.order.dto.OrderItemResponse;
import com.rubsaltech.smartdine.order.dto.OrderResponse;
import com.rubsaltech.smartdine.order.dto.RejectOrderRequest;
import com.rubsaltech.smartdine.order.dto.VoidItemRequest;
import com.rubsaltech.smartdine.order.service.DeliveryService;
import com.rubsaltech.smartdine.order.service.OrderService;
import com.rubsaltech.smartdine.platform.repository.BranchRepository;
import com.rubsaltech.smartdine.platform.repository.TenantRepository;
import com.rubsaltech.smartdine.tenancy.TenantContext;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Covers the order lifecycle API examples in SRS §260: create/accept/reject/fire/delivery. */
@RestController
public class OrderController {

    private final OrderService orderService;
    private final DeliveryService deliveryService;
    private final BranchRepository branchRepository;
    private final TenantRepository tenantRepository;

    public OrderController(OrderService orderService, DeliveryService deliveryService, BranchRepository branchRepository,
                           TenantRepository tenantRepository) {
        this.tenantRepository = tenantRepository;
        this.branchRepository = branchRepository;
        this.orderService = orderService;
        this.deliveryService = deliveryService;
    }

    @PostMapping("/api/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse createAuthenticated(@Valid @RequestBody CreateOrderRequest request) {
        return toResponse(orderService.create(request));
    }

    /** Guest/public checkout (WEB-05/06) - no staff or device credentials required. */
    @PostMapping("/api/public/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse createPublic(@Valid @RequestBody CreateOrderRequest request) {
        // No JWT here, so there is no tenant context: without one, the order would be stamped with
        // the ROOT sentinel tenant and staff of the restaurant could never see or accept it.
        UUID tenantId = branchRepository.findById(request.branchId())
                .orElseThrow(() -> new NotFoundException("Branch not found")).getTenantId();
        if (!tenantRepository.isActive(tenantId)) {
            throw new ForbiddenException("This restaurant is not taking online orders at the moment.");
        }
        TenantContext.set(tenantId, null, null, null);
        try {
            return toResponse(orderService.create(request));
        } finally {
            TenantContext.clear();
        }
    }

    @PostMapping("/api/orders/{id}/items")
    public OrderResponse addItems(@PathVariable UUID id, @Valid @RequestBody AddItemsRequest request) {
        return toResponse(orderService.addItems(id, request.items()));
    }

    @PostMapping("/api/orders/{id}/accept")
    public OrderResponse accept(@PathVariable UUID id) {
        return toResponse(orderService.accept(id));
    }

    @PostMapping("/api/orders/{id}/reject")
    public OrderResponse reject(@PathVariable UUID id, @Valid @RequestBody RejectOrderRequest request) {
        return toResponse(orderService.reject(id, request.reason()));
    }

    @PostMapping("/api/orders/{id}/fire")
    public OrderResponse fire(@PathVariable UUID id, @RequestBody(required = false) FireItemsRequest request) {
        var itemIds = request != null ? request.itemIds() : null;
        return toResponse(orderService.fire(id, itemIds));
    }

    @PostMapping("/api/orders/{id}/items/{itemId}/void")
    public OrderResponse voidItem(@PathVariable UUID id, @PathVariable UUID itemId,
                                   @Valid @RequestBody VoidItemRequest request) {
        return toResponse(orderService.voidItem(id, itemId, request.reason()));
    }

    @PostMapping("/api/orders/{id}/cancel")
    public OrderResponse cancel(@PathVariable UUID id, @Valid @RequestBody RejectOrderRequest request) {
        return toResponse(orderService.cancel(id, request.reason()));
    }

    @PostMapping("/api/orders/{id}/complete")
    public OrderResponse complete(@PathVariable UUID id) {
        return toResponse(orderService.complete(id));
    }

    @GetMapping("/api/orders/{id}")
    public OrderResponse get(@PathVariable UUID id) {
        return toResponse(orderService.get(id));
    }

    /** WEB-10: track with the reference ("SD-10458") and the phone number used to order. */
    @GetMapping("/api/public/tenants/{tenantId}/orders/track")
    public com.rubsaltech.smartdine.order.dto.OrderTrackingView trackByReference(@PathVariable UUID tenantId,
                                                                                 @RequestParam String reference,
                                                                                 @RequestParam String phone) {
        return orderService.trackByReference(tenantId, reference, phone);
    }

    @GetMapping("/api/public/orders/{id}/track")
    public com.rubsaltech.smartdine.order.dto.OrderTrackingView track(@PathVariable UUID id, @RequestParam String phone) {
        return orderService.trackPublic(id, phone);
    }

    @GetMapping("/api/orders")
    public List<OrderResponse> search(@RequestParam(required = false) UUID branchId,
                                       @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate from,
                                       @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate to,
                                       @RequestParam(required = false) OrderStatus status,
                                       @RequestParam(required = false) OrderSource source,
                                       @RequestParam(required = false) FulfillmentType fulfillmentType,
                                       @RequestParam(required = false) Integer limit) {
        return orderService.search(branchId, from, to, status, source, fulfillmentType, limit).stream()
                .map(this::toResponse).toList();
    }

    @GetMapping("/api/orders/{id}/delivery")
    public DeliveryDetailsResponse getDelivery(@PathVariable UUID id) {
        return DeliveryDetailsResponse.from(deliveryService.get(id));
    }

    /** POS: previous delivery for a caller's phone number (204 when there is none). */
    @GetMapping("/api/branches/{branchId}/delivery-customers")
    public org.springframework.http.ResponseEntity<DeliveryDetailsResponse> deliveryCustomer(@PathVariable UUID branchId,
                                                                                             @RequestParam String phone) {
        return deliveryService.lastForPhone(branchId, phone).map(DeliveryDetailsResponse::from)
                .map(org.springframework.http.ResponseEntity::ok)
                .orElseGet(() -> org.springframework.http.ResponseEntity.noContent().build());
    }

    @PatchMapping("/api/orders/{id}/delivery")
    public DeliveryDetailsResponse updateDelivery(@PathVariable UUID id, @Valid @RequestBody DeliveryStatusUpdateRequest request) {
        return DeliveryDetailsResponse.from(deliveryService.updateStatus(id, request));
    }

    private OrderResponse toResponse(Order order) {
        var items = orderService.items(order.getId()).stream().map(this::toItemResponse).toList();
        return OrderResponse.from(order, items);
    }

    private OrderItemResponse toItemResponse(OrderItem item) {
        var modifiers = orderService.modifiersFor(item.getId()).stream().map(OrderItemModifierResponse::from).toList();
        return OrderItemResponse.from(item, modifiers);
    }
}
