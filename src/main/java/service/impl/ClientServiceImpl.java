package service.impl;

import jakarta.persistence.EntityNotFoundException;
import domain.Client;
import dto.request.ClientRequestDTO;
import dto.request.ClientUpdateRequestDTO;
import dto.response.ClientResponseDTO;
import lombok.RequiredArgsConstructor;
import mapper.ClientMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import repository.ClientRepository;
import service.ClientService;

import java.util.List;

/** Field rules (not blank, max length) are checked on the request DTOs by @Valid in the controller. */
@Service
@RequiredArgsConstructor
@Transactional
public class ClientServiceImpl implements ClientService {
    private final ClientRepository clientRepository;
    private final ClientMapper clientMapper;

    @Override
    public ClientResponseDTO create(ClientRequestDTO request) {
        Client client = clientMapper.toEntity(request);
        client.setName(client.getName().strip());
        client.setSurName(client.getSurName().strip());
        return clientMapper.toDto(clientRepository.save(client));
    }

    @Override
    @Transactional(readOnly = true)
    public ClientResponseDTO findById(Long id) {
        return clientMapper.toDto(getClientById(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClientResponseDTO> findAll() {
        return clientRepository.findAll().stream()
                .map(clientMapper::toDto)
                .toList();
    }

    @Override
    public ClientResponseDTO update(ClientUpdateRequestDTO request) {
        Client client = getClientById(request.id());

        client.setName(request.name().strip());
        client.setSurName(request.surname().strip());

        clientRepository.save(client);

        return clientMapper.toDto(client);
    }

    @Override
    public void delete(Long id) {
        clientRepository.delete(getClientById(id));
    }

    private Client getClientById(Long id) {
        return clientRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Client with id " + id + " does not exist"));
    }
}
