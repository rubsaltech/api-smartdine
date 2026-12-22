package com.rubsaltech.smartdine.printing.service;

import com.rubsaltech.smartdine.common.exception.BadRequestException;
import com.rubsaltech.smartdine.common.exception.ConflictException;
import com.rubsaltech.smartdine.common.exception.NotFoundException;
import com.rubsaltech.smartdine.menu.repository.ProductRepository;
import com.rubsaltech.smartdine.platform.Branch;
import com.rubsaltech.smartdine.platform.repository.BranchRepository;
import com.rubsaltech.smartdine.platform.service.BranchService;
import com.rubsaltech.smartdine.printing.ConnectionType;
import com.rubsaltech.smartdine.printing.StationPrinter;
import com.rubsaltech.smartdine.printing.dto.StationPrinterDtos.StationPrinterRequest;
import com.rubsaltech.smartdine.printing.repository.StationPrinterRepository;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Printer settings per station of a branch (KITCHEN, GRILL, BAR, ...). */
@Service
public class StationPrinterService {

    private static final Pattern STATION = Pattern.compile("[A-Z0-9_]{1,30}");
    private static final Pattern HOST = Pattern.compile("[A-Za-z0-9.\\-:\\[\\]]{1,120}");

    private final StationPrinterRepository repository;
    private final BranchRepository branchRepository;
    private final ProductRepository productRepository;

    public StationPrinterService(StationPrinterRepository repository, BranchRepository branchRepository,
                                 ProductRepository productRepository) {
        this.repository = repository;
        this.branchRepository = branchRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public List<StationPrinter> list(UUID branchId) {
        BranchService.requireBranchScope(branchId);
        return repository.findAllByBranchIdOrderByStationAsc(branchId);
    }

    /** Every station code known in the business: from printers of any branch and from menu items. */
    @Transactional(readOnly = true)
    public List<String> stations() {
        TreeSet<String> all = new TreeSet<>();
        all.add("KITCHEN");
        repository.findAllByOrderByStationAsc().forEach(p -> all.add(p.getStation()));
        productRepository.findDistinctStations().stream().filter(s -> s != null && !s.isBlank()).forEach(all::add);
        return List.copyOf(all);
    }

    /** The printer that prints a station's tickets: its own, else the branch's catch-all printer. */
    @Transactional(readOnly = true)
    public Optional<StationPrinter> printerFor(UUID branchId, String station) {
        Optional<StationPrinter> own = repository.findByBranchIdAndStation(branchId, normalize(station)).filter(StationPrinter::isEnabled);
        return own.isPresent() ? own : repository.findByBranchIdAndCatchAllTrue(branchId).filter(StationPrinter::isEnabled);
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public StationPrinter create(UUID branchId, StationPrinterRequest request) {
        BranchService.requireBranchScope(branchId);
        Branch branch = branchRepository.findById(branchId).orElseThrow(() -> new NotFoundException("Branch not found"));
        StationPrinter printer = new StationPrinter();
        printer.setBranch(branch);
        apply(printer, request);
        return repository.save(printer);
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public StationPrinter update(UUID id, StationPrinterRequest request) {
        StationPrinter printer = repository.findById(id).orElseThrow(() -> new NotFoundException("Printer not found"));
        BranchService.requireBranchScope(printer.getBranch().getId());
        apply(printer, request);
        return repository.save(printer);
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public void delete(UUID id) {
        StationPrinter printer = repository.findById(id).orElseThrow(() -> new NotFoundException("Printer not found"));
        BranchService.requireBranchScope(printer.getBranch().getId());
        repository.delete(printer);
    }

    private void apply(StationPrinter printer, StationPrinterRequest r) {
        UUID branchId = printer.getBranch().getId();
        String station = normalize(r.station());
        if (!STATION.matcher(station).matches()) {
            throw new BadRequestException("Station may only use letters, numbers and spaces (e.g. GRILL, COLD BAR)");
        }
        repository.findByBranchIdAndStation(branchId, station)
                .filter(other -> !other.getId().equals(printer.getId()))
                .ifPresent(other -> {
                    throw new ConflictException("Station " + station + " already has a printer in this branch");
                });

        String address = r.address() == null || r.address().isBlank() ? null : r.address().trim();
        Integer port = r.port();
        if (r.connectionType() == ConnectionType.NETWORK) {
            if (address == null || !HOST.matcher(address).matches()) {
                throw new BadRequestException("Enter the printer's IP address (e.g. 192.168.1.50)");
            }
            if (port == null) {
                port = 9100;
            }
        } else {
            port = null;
        }
        int width = r.paperWidthMm() == null ? 80 : r.paperWidthMm();
        if (width != 58 && width != 80) {
            throw new BadRequestException("Paper width must be 58 or 80 mm");
        }

        boolean catchAll = Boolean.TRUE.equals(r.catchAll());
        if (catchAll) {
            // Only one printer per branch takes the items of stations without a printer.
            repository.findByBranchIdAndCatchAllTrue(branchId)
                    .filter(other -> !other.getId().equals(printer.getId()))
                    .ifPresent(other -> {
                        other.setCatchAll(false);
                        repository.saveAndFlush(other);
                    });
        }

        printer.setStation(station);
        printer.setPrinterName(r.printerName().trim());
        printer.setConnectionType(r.connectionType());
        printer.setAddress(address);
        printer.setPort(port);
        printer.setPaperWidthMm(width);
        printer.setCopies(r.copies() == null ? 1 : r.copies());
        printer.setCatchAll(catchAll);
        printer.setEnabled(r.enabled() == null || r.enabled());
    }

    /** "cold bar" -> "COLD_BAR": the same form as a product's station. */
    public static String normalize(String station) {
        return station == null ? "" : station.trim().toUpperCase(Locale.ROOT).replaceAll("[\\s\\-]+", "_");
    }
}
