package com.rubsaltech.smartdine.reporting;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    /** Dashboard + Payment Report. branchId omitted = all branches; dates default to the last 7 days. */
    @GetMapping("/api/reports/summary")
    public ReportService.Summary summary(@RequestParam(required = false) UUID branchId,
                                         @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate from,
                                         @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate to) {
        return reportService.summary(branchId, from, to);
    }

    @GetMapping("/api/reports/branches-today")
    public List<ReportService.BranchToday> branchesToday() {
        return reportService.branchesToday();
    }

    @GetMapping("/api/customers")
    public List<ReportService.CustomerRow> customers(@RequestParam(required = false) UUID branchId) {
        return reportService.customers(branchId);
    }

    @GetMapping("/api/audit-events")
    public List<ReportService.AuditRow> auditEvents(@RequestParam(defaultValue = "100") int limit) {
        return reportService.auditLog(limit);
    }
}
