package dto.response;

import domain.Specialization;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MechanicResponseDTO {

    private Long id;
    private String name;
    private boolean available;
    private List<Specialization> specializations;
}
