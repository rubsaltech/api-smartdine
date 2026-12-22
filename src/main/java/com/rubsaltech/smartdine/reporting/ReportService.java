package com.rubsaltech.smartdine.reporting;

import com.rubsaltech.smartdine.common.exception.BadRequestException;
import com.rubsaltech.smartdine.common.exception.ForbiddenException;
import com.rubsaltech.smartdine.events.AuditEvent;
import com.rubsaltech.smartdine.events.repository.AuditEventRepository;
import com.rubsaltech.smartdine.order.Order;
import com.rubsaltech.smartdine.order.OrderSource;
import com.rubsaltech.smartdine.order.OrderStatus;
import com.rubsaltech.smartdine.order.PaymentStatus;
import com.rubsaltech.smartdine.order.repository.OrderRepository;
import com.rubsaltech.smartdine.platform.AppUser;
import com.rubsaltech.smartdine.platform.Branch;
import com.rubsaltech.smartdine.platform.repository.AppUserRepository;
import com.rubsaltech.smartdine.platform.repository.BranchRepository;
import com.rubsaltech.smartdine.security.CurrentUser;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** BO-10: read-only reporting computed from orders (no separate reporting store yet). */
@Service
public class ReportService {

    /** Orders that never became a sale. */
    private static final Set<OrderStatus> NOT_SALES = EnumSet.of(OrderStatus.REJECTED, OrderStatus.CANCELLED);
    private static final Set<PaymentStatus> PAID = EnumSet.of(PaymentStatus.PAID, PaymentStatus.PARTIALLY_REFUNDED);
    private static final long MAX_RANGE_DAYS = 366;

    private final OrderRepository orderRepository;
    private final BranchRepository branchRepository;
    private final AuditEventRepository auditEventRepository;
    private final AppUserRepository appUserRepository;

    public ReportService(OrderRepository orderRepository, BranchRepository branchRepository,
                         AuditEventRepository auditEventRepository, AppUserRepository appUserRepository) {
        this.orderRepository = orderRepository;
        this.branchRepository = branchRepository;
        this.auditEventRepository = auditEventRepository;
        this.appUserRepository = appUserRepository;
    }

    public record DayPoint(LocalDate date, long salesMinor, long orders) {}

    public record ChannelRow(String channel, long orders, long salesMinor, long paidMinor) {}

    public record Summary(
            UUID branchId, LocalDate from, LocalDate to, String currency,
            long totalSalesMinor, long orders, long avgOrderValueMinor,
            Double salesChangePct, Double ordersChangePct, Double avgOrderValueChangePct,
            Double foodCostPct,
            long paidMinor, long paidOrders, long unpaidMinor, long unpaidOrders,
            long refundedMinor, long cancelledOrders,
            List<DayPoint> salesByDay, List<ChannelRow> byChannel) {}

    public record BranchToday(UUID branchId, LocalDate businessDate, long orders, long salesMinor, String currency) {}

    public record CustomerRow(String key, String name, String phone, String email, long orders,
                              long totalSpentMinor, String currency, Instant lastOrderAt, List<String> channels) {}

    public record AuditRow(UUID id, Instant createdAt, String action, String entityType, UUID entityId,
                           UUID branchId, String actorName, String reason, Map<String, Object> metadata) {}

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional(readOnly = true)
    public Summary summary(UUID branchId, LocalDate from, LocalDate to) {
        branchId = scopeBranch(branchId);
        LocalDate end = to != null ? to : LocalDate.now();
        LocalDate start = from != null ? from : end.minusDays(6);
        if (start.isAfter(end)) {
            throw new BadRequestException("'from' must be on or before 'to'");
        }
        long days = ChronoUnit.DAYS.between(start, end) + 1;
        if (days > MAX_RANGE_DAYS) {
            throw new BadRequestException("Date range is limited to " + MAX_RANGE_DAYS + " days");
        }

        List<Order> orders = load(branchId, start, end);
        List<Order> previous = load(branchId, start.minusDays(days), start.minusDays(1));

        List<Order> sales = orders.stream().filter(o -> !NOT_SALES.contains(o.getStatus())).toList();
        List<Order> prevSales = previous.stream().filter(o -> !NOT_SALES.contains(o.getStatus())).toList();

        long total = sum(sales);
        long count = sales.size();
        long aov = count == 0 ? 0 : total / count;
        long prevTotal = sum(prevSales);
        long prevCount = prevSales.size();
        long prevAov = prevCount == 0 ? 0 : prevTotal / prevCount;

        Map<LocalDate, List<Order>> byDate = sales.stream().collect(Collectors.groupingBy(Order::getBusinessDate));
        List<DayPoint> trend = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            List<Order> day = byDate.getOrDefault(d, List.of());
            trend.add(new DayPoint(d, sum(day), day.size()));
        }

        Map<String, List<Order>> byChannel = new LinkedHashMap<>();
        for (String channel : List.of("TILL", "KIOSK", "ONLINE")) {
            byChannel.put(channel, new ArrayList<>());
        }
        sales.forEach(o -> byChannel.get(channelOf(o.getSource())).add(o));
        List<ChannelRow> channels = byChannel.entrySet().stream()
                .map(e -> new ChannelRow(e.getKey(), e.getValue().size(), sum(e.getValue()),
                        sum(e.getValue().stream().filter(o -> PAID.contains(o.getPaymentStatus())).toList())))
                .toList();

        List<Order> paid = sales.stream().filter(o -> PAID.contains(o.getPaymentStatus())).toList();
        List<Order> refunded = orders.stream().filter(o -> o.getPaymentStatus() == PaymentStatus.REFUNDED).toList();
        List<Order> unpaid = sales.stream()
                .filter(o -> !PAID.contains(o.getPaymentStatus()) && o.getPaymentStatus() != PaymentStatus.REFUNDED)
                .toList();
        long cancelled = orders.stream().filter(o -> NOT_SALES.contains(o.getStatus())).count();

        return new Summary(branchId, start, end, currencyFor(branchId, orders),
                total, count, aov,
                change(total, prevTotal), change(count, prevCount), change(aov, prevAov),
                null, // food cost needs recipes + ingredient costs, which are not set up yet
                sum(paid), paid.size(), sum(unpaid), unpaid.size(), sum(refunded), cancelled,
                trend, channels);
    }

    /** Branch Management list: each branch's orders and sales for its own current business date. */
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional(readOnly = true)
    public List<BranchToday> branchesToday() {
        UUID scoped = CurrentUser.get().branchId();
        List<Branch> branches = branchRepository.findAllByTenantId(CurrentUser.get().tenantId()).stream()
                .filter(b -> scoped == null || b.getId().equals(scoped))
                .toList();
        List<BranchToday> rows = new ArrayList<>();
        for (Branch branch : branches) {
            LocalDate today = LocalDate.now(ZoneId.of(branch.getTimezone()));
            List<Order> sales = orderRepository
                    .findAllByBranchIdAndBusinessDateBetweenOrderByCreatedAtDesc(branch.getId(), today, today).stream()
                    .filter(o -> !NOT_SALES.contains(o.getStatus()))
                    .toList();
            rows.add(new BranchToday(branch.getId(), today, sales.size(), sum(sales), branch.getCurrency()));
        }
        return rows;
    }

    /** Customers are derived from orders that carried contact details (guest checkout, delivery, kiosk). */
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional(readOnly = true)
    public List<CustomerRow> customers(UUID branchId) {
        branchId = scopeBranch(branchId);
        List<Order> orders = branchId != null
                ? orderRepository.findAllByBranchIdOrderByCreatedAtDesc(branchId)
                : orderRepository.findAllByOrderByCreatedAtDesc();

        Map<String, List<Order>> grouped = new LinkedHashMap<>();
        for (Order o : orders) {
            String key = customerKey(o);
            if (key != null) {
                grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(o);
            }
        }
        return grouped.entrySet().stream().map(e -> {
            List<Order> list = e.getValue(); // newest first
            List<Order> sales = list.stream().filter(o -> !NOT_SALES.contains(o.getStatus())).toList();
            Order latest = list.get(0);
            String name = list.stream().map(Order::getCustomerName).filter(n -> n != null && !n.isBlank())
                    .findFirst().orElse(null);
            String phone = list.stream().map(Order::getCustomerPhone).filter(p -> p != null && !p.isBlank())
                    .findFirst().orElse(null);
            String email = list.stream().map(Order::getCustomerEmail).filter(m -> m != null && !m.isBlank())
                    .findFirst().orElse(null);
            List<String> channels = list.stream().map(o -> channelOf(o.getSource())).distinct().toList();
            return new CustomerRow(e.getKey(), name, phone, email, list.size(), sum(sales), latest.getCurrency(),
                    latest.getCreatedAt(), channels);
        }).toList();
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional(readOnly = true)
    public List<AuditRow> auditLog(int limit) {
        int size = Math.max(1, Math.min(limit, 500));
        UUID scoped = CurrentUser.get().branchId();
        Map<UUID, String> names = appUserRepository.findAllByTenantId(CurrentUser.get().tenantId()).stream()
                .collect(Collectors.toMap(AppUser::getId, AppUser::getFullName));
        return auditEventRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, size)).stream()
                .filter(a -> scoped == null || scoped.equals(a.getBranchId()))
                .map(a -> new AuditRow(a.getId(), a.getCreatedAt(), a.getAction(), a.getEntityType(), a.getEntityId(),
                        a.getBranchId(), actorName(a, names), a.getReason(), a.getMetadata()))
                .toList();
    }

    private static String actorName(AuditEvent a, Map<UUID, String> names) {
        if (a.getActorUserId() != null) {
            return names.getOrDefault(a.getActorUserId(), "User");
        }
        if (a.getActorDeviceId() != null) {
            return "Device";
        }
        return "System / guest";
    }

    private UUID scopeBranch(UUID requested) {
        UUID scoped = CurrentUser.get().branchId();
        if (scoped == null) {
            return requested;
        }
        if (requested != null && !requested.equals(scoped)) {
            throw new ForbiddenException("Not permitted for this branch");
        }
        return scoped;
    }

    private List<Order> load(UUID branchId, LocalDate from, LocalDate to) {
        return branchId != null
                ? orderRepository.findAllByBranchIdAndBusinessDateBetweenOrderByCreatedAtDesc(branchId, from, to)
                : orderRepository.findAllByBusinessDateBetweenOrderByCreatedAtDesc(from, to);
    }

    private String currencyFor(UUID branchId, List<Order> orders) {
        if (branchId != null) {
            return branchRepository.findById(branchId).map(Branch::getCurrency).orElse("EUR");
        }
        if (!orders.isEmpty()) {
            return orders.get(0).getCurrency();
        }
        return branchRepository.findAllByTenantId(CurrentUser.get().tenantId()).stream()
                .map(Branch::getCurrency).findFirst().orElse("EUR");
    }

    static String channelOf(OrderSource source) {
        return switch (source) {
            case POS, WAITER -> "TILL";
            case KIOSK -> "KIOSK";
            case ONLINE -> "ONLINE";
        };
    }

    private static String customerKey(Order o) {
        if (o.getCustomerPhone() != null && !o.getCustomerPhone().isBlank()) {
            return "tel:" + o.getCustomerPhone().replaceAll("[^0-9+]", "");
        }
        if (o.getCustomerEmail() != null && !o.getCustomerEmail().isBlank()) {
            return "mail:" + o.getCustomerEmail().trim().toLowerCase(Locale.ROOT);
        }
        return null; // walk-in orders with at most a name are not customers we can recognise again
    }

    private static long sum(List<Order> orders) {
        return orders.stream().mapToLong(Order::getTotalMinor).sum();
    }

    private static Double change(long current, long previous) {
        if (previous == 0) {
            return current == 0 ? 0.0 : null; // no baseline to compare against
        }
        return Math.round((current - previous) * 1000.0 / previous) / 10.0;
    }
}
