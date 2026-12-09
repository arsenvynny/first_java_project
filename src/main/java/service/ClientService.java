package service;

import dto.request.ClientRequestDTO;
import dto.request.ClientUpdateRequestDTO;
import dto.response.ClientResponseDTO;

import java.util.List;

public interface ClientService {
    ClientResponseDTO create(ClientRequestDTO request);

    ClientResponseDTO findById(Long id);

    List<ClientResponseDTO> findAll();

    ClientResponseDTO update(ClientUpdateRequestDTO request);

    void delete(Long id);
}
