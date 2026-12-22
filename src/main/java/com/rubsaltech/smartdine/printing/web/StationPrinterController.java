package com.rubsaltech.smartdine.printing.web;

import com.rubsaltech.smartdine.printing.dto.StationPrinterDtos.StationList;
import com.rubsaltech.smartdine.printing.dto.StationPrinterDtos.StationPrinterRequest;
import com.rubsaltech.smartdine.printing.dto.StationPrinterDtos.StationPrinterResponse;
import com.rubsaltech.smartdine.printing.service.StationPrinterService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Printer of each station (KITCHEN, GRILL, BAR...) of a branch. */
@RestController
public class StationPrinterController {

    private final StationPrinterService service;

    public StationPrinterController(StationPrinterService service) {
        this.service = service;
    }

    @GetMapping("/api/branches/{branchId}/station-printers")
    public List<StationPrinterResponse> list(@PathVariable UUID branchId) {
        return service.list(branchId).stream().map(StationPrinterResponse::from).toList();
    }

    @PostMapping("/api/branches/{branchId}/station-printers")
    @ResponseStatus(HttpStatus.CREATED)
    public StationPrinterResponse create(@PathVariable UUID branchId, @Valid @RequestBody StationPrinterRequest request) {
        return StationPrinterResponse.from(service.create(branchId, request));
    }

    @PutMapping("/api/station-printers/{id}")
    public StationPrinterResponse update(@PathVariable UUID id, @Valid @RequestBody StationPrinterRequest request) {
        return StationPrinterResponse.from(service.update(id, request));
    }

    @DeleteMapping("/api/station-printers/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }

    @GetMapping("/api/stations")
    public StationList stations() {
        return new StationList(service.stations());
    }
}
