package service.impl;

import domain.Client;
import dto.request.ClientRequestDTO;
import dto.response.ClientResponseDTO;
import lombok.RequiredArgsConstructor;
import mapper.ClientMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import repository.ClientRepository;
import service.ClientService;

import java.util.List;

/** Field rules (not blank, max length) are checked on ClientRequestDTO by @Valid in the controller. */
@Service
@RequiredArgsConstructor
@Transactional
public class ClientServiceImpl implements ClientService {
    private final ClientRepository repository;

    @Override
    public ClientResponseDTO create(ClientRequestDTO request) {
        Client client = ClientMapper.toEntity(request);
        stripNames(client);
        return ClientMapper.toDto(repository.save(client));
    }

    @Override
    @Transactional(readOnly = true)
    public ClientResponseDTO findById(Long id) {
        return ClientMapper.toDto(getExistingClient(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClientResponseDTO> findAll() {
        return repository.findAll().stream()
                .map(ClientMapper::toDto)
                .toList();
    }

    @Override
    public ClientResponseDTO update(Long id, ClientRequestDTO request) {
        Client client = getExistingClient(id);
        client.setName(request.name());
        client.setSurName(request.surname());
        stripNames(client);
        return ClientMapper.toDto(client);
    }

    @Override
    public void delete(Long id) {
        repository.delete(getExistingClient(id));
    }

    private Client getExistingClient(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Client with id " + id + " does not exist"));
    }

    /** Removes spaces around the name and surname before they are saved. */
    private static void stripNames(Client client) {
        client.setName(client.getName().strip());
        client.setSurName(client.getSurName().strip());
    }
}
