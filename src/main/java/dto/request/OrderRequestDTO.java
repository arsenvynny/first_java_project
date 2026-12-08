package dto.request;

import domain.Priority;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Status, mechanic and works are set later by the repair workflow, not on creation. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderRequestDTO {

    @NotNull(message = "Car is required")
    private Long carId;

    @NotNull(message = "Priority is required")
    private Priority priority;
}
