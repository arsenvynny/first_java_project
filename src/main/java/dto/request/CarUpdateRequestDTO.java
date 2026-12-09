package dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** VIN code and owner identify the car, so they cannot be changed. */
public record CarUpdateRequestDTO(
        @NotNull(message = "Car id is required")
        Long id,

        @NotBlank(message = "Mark cannot be blank")
        @Size(max = 50, message = "Mark must be at most {max} characters")
        String mark,

        @NotBlank(message = "Model cannot be blank")
        @Size(max = 50, message = "Model must be at most {max} characters")
        String model,

        @NotNull(message = "Year is required")
        @Min(value = 1886, message = "Year must be {value} or later")
        Integer year
) {
}
