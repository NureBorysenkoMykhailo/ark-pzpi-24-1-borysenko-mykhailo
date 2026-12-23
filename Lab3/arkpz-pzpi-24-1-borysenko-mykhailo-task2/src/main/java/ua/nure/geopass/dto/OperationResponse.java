package ua.nure.geopass.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.time.Instant;
import ua.nure.geopass.domain.*;

/** Entry of the sample operation journal. */
public record OperationResponse(OperationType type, String note,
        @Schema(description = "Null for operations performed by a device") String userName,
        Instant performedAt) {
    public static OperationResponse from(SampleOperation o) {
        String userName = o.getUser() == null ? null : o.getUser().getDisplayName();
        return new OperationResponse(o.getType(), o.getNote(), userName, o.getPerformedAt());
    }
}
