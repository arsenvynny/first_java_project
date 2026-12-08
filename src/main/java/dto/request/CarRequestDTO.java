package dto.request;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CarRequestDTO {

    @NotNull(message = "Owner is required")
    private Long ownerId;

    @NotBlank(message = "Mark cannot be blank")
    @Size(max = 50, message = "Mark must be at most {max} characters")
    private String mark;

    @NotBlank(message = "Model cannot be blank")
    @Size(max = 50, message = "Model must be at most {max} characters")
    private String model;

    @NotNull(message = "Year is required")
    @Min(value = 1886, message = "Year must be {value} or later")
    private Integer year;

    @NotBlank(message = "VIN code cannot be blank")
    @Size(min = 17, max = 17, message = "VIN code must be exactly {max} characters")
    private String vinCode;
}
