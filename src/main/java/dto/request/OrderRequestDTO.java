package dto.request;

import domain.Priority;
import jakarta.validation.constraints.NotNull;

/** Status, mechanic and works are set later by the repair workflow, not on creation. */
public record OrderRequestDTO(
        @NotNull(message = "Car is required")
        Long carId,

        @NotNull(message = "Priority is required")
        Priority priority
) {
}
