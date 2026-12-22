package com.rubsaltech.smartdine.printing.dto;

import com.rubsaltech.smartdine.printing.ConnectionType;
import com.rubsaltech.smartdine.printing.StationPrinter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public final class StationPrinterDtos {

    private StationPrinterDtos() {
    }

    public record StationPrinterRequest(
            @NotBlank @Size(max = 30) String station,
            @NotBlank @Size(max = 80) String printerName,
            @NotNull ConnectionType connectionType,
            @Size(max = 120) String address,
            @Min(1) @Max(65535) Integer port,
            Integer paperWidthMm,
            @Min(1) @Max(5) Integer copies,
            Boolean catchAll,
            Boolean enabled) {
    }

    public record StationPrinterResponse(UUID id, UUID branchId, String station, String printerName,
                                         ConnectionType connectionType, String address, Integer port,
                                         int paperWidthMm, int copies, boolean catchAll, boolean enabled) {
        public static StationPrinterResponse from(StationPrinter p) {
            return new StationPrinterResponse(p.getId(), p.getBranch().getId(), p.getStation(), p.getPrinterName(),
                    p.getConnectionType(), p.getAddress(), p.getPort(), p.getPaperWidthMm(), p.getCopies(),
                    p.isCatchAll(), p.isEnabled());
        }
    }

    /** Station codes in use in the business (printers + menu items), for the product editor's picker. */
    public record StationList(List<String> stations) {
    }
}
