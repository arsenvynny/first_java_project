package dto.request;

import domain.Specialization;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MechanicRequestDTO {

    @NotBlank(message = "Name cannot be blank")
    @Size(max = 30, message = "Name must be at most {max} characters")
    private String name;

    @NotEmpty(message = "At least one specialization is required")
    private List<@NotNull(message = "Specialization cannot be null") Specialization> specializations;
}
