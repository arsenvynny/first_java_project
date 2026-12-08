package dto.request;

import domain.Specialization;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** A new work item is not completed and not attached to an order yet. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WorkRequestDTO {

    @NotBlank(message = "Description cannot be blank")
    @Size(max = 255, message = "Description must be at most {max} characters")
    private String description;

    @NotNull(message = "Work cost is required")
    @PositiveOrZero(message = "Work cost cannot be negative")
    @Digits(integer = 10, fraction = 2, message = "Work cost must have at most 10 integer and 2 decimal digits")
    private BigDecimal workCost;

    @NotNull(message = "Auto parts cost is required")
    @PositiveOrZero(message = "Auto parts cost cannot be negative")
    @Digits(integer = 10, fraction = 2, message = "Auto parts cost must have at most 10 integer and 2 decimal digits")
    private BigDecimal autoPartsCost;

    @NotNull(message = "Specialization is required")
    private Specialization specialization;
}
