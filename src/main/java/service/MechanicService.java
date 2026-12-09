package service;

import dto.request.MechanicUpdateRequestDTO;
import dto.response.MechanicResponseDTO;
import domain.Mechanic;

import java.util.List;

public interface MechanicService {
    Mechanic create(Mechanic mechanic);

    MechanicResponseDTO update(MechanicUpdateRequestDTO request);

    Mechanic findById(Long id);

    List<Mechanic> findAll();

    void delete(Long id);
}
