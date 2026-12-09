package dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ClientUpdateRequestDTO(
        @NotNull(message = "Client id is required")
        Long id,

        @NotBlank(message = "Name cannot be blank")
        @Size(max = 30, message = "Name must be at most {max} characters")
        String name,

        @NotBlank(message = "Surname cannot be blank")
        @Size(max = 50, message = "Surname must be at most {max} characters")
        String surname
) {
}
