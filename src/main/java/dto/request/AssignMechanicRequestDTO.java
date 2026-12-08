package dto.request;

import jakarta.validation.constraints.NotNull;

public record AssignMechanicRequestDTO(
        @NotNull(message = "Mechanic is required")
        Long mechanicId
) {
}
