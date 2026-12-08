package dto.request;

import domain.Specialization;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** A new mechanic is always available, so there is no "available" field. */
public record MechanicRequestDTO(
        @NotBlank(message = "Name cannot be blank")
        @Size(max = 30, message = "Name must be at most {max} characters")
        String name,

        @NotEmpty(message = "At least one specialization is required")
        List<@NotNull(message = "Specialization cannot be null") Specialization> specializations
) {
}
