package dto.request;

import domain.Specialization;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** A work item is added to an order, so the order id comes from the URL, not from this DTO. */
public record WorkRequestDTO(
        @NotBlank(message = "Description cannot be blank")
        @Size(max = 255, message = "Description must be at most {max} characters")
        String description,

        @NotNull(message = "Work cost is required")
        @PositiveOrZero(message = "Work cost cannot be negative")
        @Digits(integer = 10, fraction = 2, message = "Work cost must have at most 10 integer and 2 decimal digits")
        BigDecimal workCost,

        @NotNull(message = "Auto parts cost is required")
        @PositiveOrZero(message = "Auto parts cost cannot be negative")
        @Digits(integer = 10, fraction = 2, message = "Auto parts cost must have at most 10 integer and 2 decimal digits")
        BigDecimal autoPartsCost,

        @NotNull(message = "Specialization is required")
        Specialization specialization
) {
}
