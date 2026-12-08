package controller;

import mapper.ClientMapper;
import dto.request.ClientRequestDTO;
import dto.response.ClientResponseDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import service.ClientService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/clients")
@RequiredArgsConstructor
@Transactional
public class ClientController {

    private final ClientService clientService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClientResponseDTO createClient(@Valid @RequestBody ClientRequestDTO request) {
        return ClientMapper.toDto(clientService.create(ClientMapper.toEntity(request)));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ClientResponseDTO findById(@PathVariable Long id) {
        return ClientMapper.toDto(clientService.findById(id));
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<ClientResponseDTO> findAll() {
        return clientService.findAll().stream().map(ClientMapper::toDto).toList();
    }

    @DeleteMapping("/{id}")
    public void deleteClient(@PathVariable Long id) {
        clientService.delete(id);
    }
}
