package dto.response;

import domain.Specialization;

import java.util.List;

public record MechanicResponseDTO(
        Long id,
        String name,
        boolean available,
        List<Specialization> specializations
) {
}
