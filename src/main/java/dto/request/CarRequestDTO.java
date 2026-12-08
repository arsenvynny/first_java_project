package dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CarRequestDTO(
        @NotNull(message = "Owner is required")
        Long ownerId,

        @NotBlank(message = "Mark cannot be blank")
        @Size(max = 50, message = "Mark must be at most {max} characters")
        String mark,

        @NotBlank(message = "Model cannot be blank")
        @Size(max = 50, message = "Model must be at most {max} characters")
        String model,

        @NotNull(message = "Year is required")
        @Min(value = 1886, message = "Year must be {value} or later")
        Integer year,

        @NotBlank(message = "VIN code cannot be blank")
        @Size(min = 17, max = 17, message = "VIN code must be exactly {max} characters")
        String vinCode
) {
}
