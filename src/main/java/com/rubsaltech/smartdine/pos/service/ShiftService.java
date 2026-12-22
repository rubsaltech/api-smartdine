package com.rubsaltech.smartdine.pos.service;

import com.rubsaltech.smartdine.common.exception.ConflictException;
import com.rubsaltech.smartdine.common.exception.ForbiddenException;
import com.rubsaltech.smartdine.common.exception.NotFoundException;
import com.rubsaltech.smartdine.payment.repository.PaymentAttemptRepository;
import com.rubsaltech.smartdine.platform.AppUser;
import com.rubsaltech.smartdine.platform.Branch;
import com.rubsaltech.smartdine.platform.Device;
import com.rubsaltech.smartdine.platform.repository.AppUserRepository;
import com.rubsaltech.smartdine.platform.repository.BranchRepository;
import com.rubsaltech.smartdine.platform.repository.DeviceRepository;
import com.rubsaltech.smartdine.order.FulfillmentType;
import com.rubsaltech.smartdine.order.Order;
import com.rubsaltech.smartdine.order.OrderStatus;
import com.rubsaltech.smartdine.order.repository.OrderRepository;
import com.rubsaltech.smartdine.payment.PaymentAttempt;
import com.rubsaltech.smartdine.payment.PaymentAttemptStatus;
import com.rubsaltech.smartdine.payment.PaymentProvider;
import com.rubsaltech.smartdine.pos.CashMovementType;
import com.rubsaltech.smartdine.pos.Shift;
import com.rubsaltech.smartdine.pos.ShiftCashMovement;
import com.rubsaltech.smartdine.pos.ShiftStatus;
import com.rubsaltech.smartdine.pos.dto.ShiftCloseRequest;
import com.rubsaltech.smartdine.pos.dto.ShiftOpenRequest;
import com.rubsaltech.smartdine.pos.dto.ShiftResponse;
import com.rubsaltech.smartdine.pos.dto.ShiftSummaryDtos.CashMovementRequest;
import com.rubsaltech.smartdine.pos.dto.ShiftSummaryDtos.CashMovementView;
import com.rubsaltech.smartdine.pos.dto.ShiftSummaryDtos.ShiftSummary;
import com.rubsaltech.smartdine.pos.repository.ShiftCashMovementRepository;
import com.rubsaltech.smartdine.pos.repository.ShiftRepository;
import com.rubsaltech.smartdine.security.AuthenticatedPrincipal;
import com.rubsaltech.smartdine.security.CurrentUser;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** POS-01 open / POS-10 close. */
@Service
public class ShiftService {

    private final ShiftRepository shiftRepository;
    private final AppUserRepository appUserRepository;
    private final DeviceRepository deviceRepository;
    private final BranchRepository branchRepository;
    private final PaymentAttemptRepository paymentAttemptRepository;
    private final ShiftCashMovementRepository cashMovementRepository;
    private final OrderRepository orderRepository;

    public ShiftService(ShiftRepository shiftRepository, AppUserRepository appUserRepository,
                         DeviceRepository deviceRepository, BranchRepository branchRepository,
                         PaymentAttemptRepository paymentAttemptRepository,
                         ShiftCashMovementRepository cashMovementRepository, OrderRepository orderRepository) {
        this.shiftRepository = shiftRepository;
        this.appUserRepository = appUserRepository;
        this.deviceRepository = deviceRepository;
        this.branchRepository = branchRepository;
        this.paymentAttemptRepository = paymentAttemptRepository;
        this.cashMovementRepository = cashMovementRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional
    public Shift open(ShiftOpenRequest request) {
        AuthenticatedPrincipal principal = CurrentUser.get();

        // The register is looked up within the caller's business (tenant filter), so it can't be someone else's.
        Device registerDevice = deviceRepository.findById(request.registerDeviceId())
                .orElseThrow(() -> new NotFoundException("Register device not found"));
        // Branch staff may only use their own branch's tills; owners (all branches) open the shift
        // on the register's branch, e.g. when running the POS from the back office.
        if (principal.branchId() != null && !registerDevice.getBranch().getId().equals(principal.branchId())) {
            throw new ForbiddenException("Register does not belong to your branch");
        }
        UUID branchId = registerDevice.getBranch().getId();

        shiftRepository.findByRegisterDeviceIdAndStatus(registerDevice.getId(), ShiftStatus.OPEN)
                .ifPresent(existing -> {
                    throw new ConflictException("This register already has an open shift");
                });

        AppUser operator = appUserRepository.findById(principal.userId())
                .orElseThrow(() -> new NotFoundException("User not found"));
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new NotFoundException("Branch not found"));

        Shift shift = new Shift();
        shift.setBranch(branch);
        shift.setRegisterDevice(registerDevice);
        shift.setOpenedBy(operator);
        shift.setOpeningFloatMinor(request.openingFloatMinor());
        shift.setStatus(ShiftStatus.OPEN);

        try {
            return shiftRepository.saveAndFlush(shift);
        } catch (DataIntegrityViolationException ex) {
            // Backstop against the race where two requests pass the check above concurrently;
            // the DB's partial unique index on (register_device_id) where status = 'OPEN' wins.
            throw new ConflictException("This register already has an open shift");
        }
    }

    @Transactional
    public Shift close(UUID shiftId, ShiftCloseRequest request) {
        AuthenticatedPrincipal principal = CurrentUser.get();
        Shift shift = shiftRepository.findById(shiftId)
                .orElseThrow(() -> new NotFoundException("Shift not found"));

        if (shift.getStatus() != ShiftStatus.OPEN) {
            throw new ConflictException("Shift is already closed");
        }
        if (principal.branchId() != null && !shift.getBranch().getId().equals(principal.branchId())) {
            throw new ForbiddenException("Shift does not belong to your branch");
        }

        AppUser closer = appUserRepository.findById(principal.userId())
                .orElseThrow(() -> new NotFoundException("User not found"));

        long expected = cashInTill(shift);

        shift.setExpectedCashMinor(expected);
        shift.setCountedCashMinor(request.countedCashMinor());
        shift.setVarianceMinor(request.countedCashMinor() - expected);
        shift.setClosedBy(closer);
        shift.setClosedAt(java.time.Instant.now());
        shift.setStatus(ShiftStatus.CLOSED);

        return shiftRepository.save(shift);
    }

    @Transactional(readOnly = true)
    public Shift get(UUID shiftId) {
        return shiftRepository.findById(shiftId).orElseThrow(() -> new NotFoundException("Shift not found"));
    }

    @Transactional(readOnly = true)
    public Shift getOpenForRegister(UUID registerDeviceId) {
        return shiftRepository.findByRegisterDeviceIdAndStatus(registerDeviceId, ShiftStatus.OPEN)
                .orElseThrow(() -> new NotFoundException("No open shift for this register"));
    }

    @Transactional(readOnly = true)
    public java.util.List<Shift> listForBranch(UUID branchId) {
        com.rubsaltech.smartdine.platform.service.BranchService.requireBranchScope(branchId);
        return shiftRepository.findAllByBranchId(branchId).stream()
                .sorted(java.util.Comparator.comparing(Shift::getOpenedAt).reversed())
                .limit(200)
                .toList();
    }

    /** Opening float + cash takings + cash put in - cash taken out. */
    private long cashInTill(Shift shift) {
        long cashSales = paymentAttemptRepository.sumApprovedCashByShiftId(shift.getId());
        long net = 0;
        for (ShiftCashMovement m : cashMovementRepository.findAllByShiftIdOrderByCreatedAtAsc(shift.getId())) {
            net += m.getType() == CashMovementType.IN ? m.getAmountMinor() : -m.getAmountMinor();
        }
        return shift.getOpeningFloatMinor() + cashSales + net;
    }

    @Transactional
    public CashMovementView addCashMovement(UUID shiftId, CashMovementRequest request) {
        AuthenticatedPrincipal principal = CurrentUser.get();
        Shift shift = shiftRepository.findById(shiftId).orElseThrow(() -> new NotFoundException("Shift not found"));
        if (shift.getStatus() != ShiftStatus.OPEN) {
            throw new ConflictException("Shift is already closed");
        }
        if (principal.branchId() != null && !shift.getBranch().getId().equals(principal.branchId())) {
            throw new ForbiddenException("Shift does not belong to your branch");
        }
        if (request.type() == CashMovementType.OUT && request.amountMinor() > cashInTill(shift)) {
            throw new ConflictException("There is not that much cash in the till");
        }
        ShiftCashMovement movement = new ShiftCashMovement();
        movement.setShift(shift);
        movement.setType(request.type());
        movement.setAmountMinor(request.amountMinor());
        movement.setReason(request.reason().trim());
        movement.setCreatedBy(appUserRepository.findById(principal.userId())
                .orElseThrow(() -> new NotFoundException("User not found")));
        return CashMovementView.from(cashMovementRepository.save(movement));
    }

    @Transactional(readOnly = true)
    public ShiftSummary summary(UUID shiftId) {
        AuthenticatedPrincipal principal = CurrentUser.get();
        Shift shift = shiftRepository.findById(shiftId).orElseThrow(() -> new NotFoundException("Shift not found"));
        Branch branch = shift.getBranch();
        if (principal.branchId() != null && !branch.getId().equals(principal.branchId())) {
            throw new ForbiddenException("Shift does not belong to your branch");
        }

        List<ShiftCashMovement> movements = cashMovementRepository.findAllByShiftIdOrderByCreatedAtAsc(shiftId);
        long in = movements.stream().filter(m -> m.getType() == CashMovementType.IN).mapToLong(ShiftCashMovement::getAmountMinor).sum();
        long out = movements.stream().filter(m -> m.getType() == CashMovementType.OUT).mapToLong(ShiftCashMovement::getAmountMinor).sum();
        long cashSales = paymentAttemptRepository.sumApprovedCashByShiftId(shiftId);

        LocalDate today = LocalDate.now(ZoneId.of(branch.getTimezone()));
        List<Order> todays = orderRepository.findAllByBranchIdAndBusinessDateBetweenOrderByCreatedAtDesc(branch.getId(), today, today)
                .stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED && o.getStatus() != OrderStatus.REJECTED)
                .toList();
        long total = todays.stream().mapToLong(Order::getTotalMinor).sum();
        long cashPayments = 0;
        long cardPayments = 0;
        for (Order o : todays) {
            for (PaymentAttempt p : paymentAttemptRepository.findAllByOrderId(o.getId())) {
                if (p.getStatus() != PaymentAttemptStatus.APPROVED) {
                    continue;
                }
                if (p.getProvider() == PaymentProvider.CASH) {
                    cashPayments += p.getAmountMinor();
                } else if (p.getProvider() == PaymentProvider.CARD_TERMINAL) {
                    cardPayments += p.getAmountMinor();
                }
            }
        }

        return new ShiftSummary(ShiftResponse.from(shift), shift.getOpenedBy().getFullName(),
                shift.getRegisterDevice() != null ? shift.getRegisterDevice().getName() : null,
                cashSales, in, out, shift.getOpeningFloatMinor() + cashSales + in - out,
                movements.stream().map(CashMovementView::from).toList(),
                total, todays.size(), sumBy(todays, FulfillmentType.DINE_IN), sumBy(todays, FulfillmentType.TAKEAWAY),
                sumBy(todays, FulfillmentType.DELIVERY), cashPayments, cardPayments);
    }

    private static long sumBy(List<Order> orders, FulfillmentType type) {
        return orders.stream().filter(o -> o.getFulfillmentType() == type).mapToLong(Order::getTotalMinor).sum();
    }
}
