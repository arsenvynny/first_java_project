package dto.request;

import domain.Priority;
import jakarta.validation.constraints.NotNull;

/**
 * Only the priority can be edited. Status, mechanic and works are changed
 * by the workflow actions (/approve, /start, ...), never by a plain update.
 */
public record OrderUpdateRequestDTO(
        @NotNull(message = "Order id is required")
        Long id,

        @NotNull(message = "Priority is required")
        Priority priority
) {
}
