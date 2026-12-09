package mapper;

import domain.Mechanic;
import dto.request.MechanicRequestDTO;
import dto.response.MechanicResponseDTO;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class MechanicMapper {

    public Mechanic toEntity(MechanicRequestDTO dto) {
        Mechanic mechanic = new Mechanic();
        mechanic.setName(dto.name());
        mechanic.setSpecializationList(new ArrayList<>(dto.specializations()));
        return mechanic;
    }

    public MechanicResponseDTO toDto(Mechanic mechanic) {
        if (mechanic == null) {
            return null;
        }
        return new MechanicResponseDTO(
                mechanic.getId(),
                mechanic.getName(),
                mechanic.isAvailable(),
                List.copyOf(mechanic.getSpecializationList())
        );
    }
}
