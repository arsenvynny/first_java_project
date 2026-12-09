package resource;

import dto.request.ClientRequestDTO;
import dto.request.ClientUpdateRequestDTO;
import dto.response.ClientResponseDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import service.ClientService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/clients")
@RequiredArgsConstructor
public class ClientResource {

    private final ClientService clientService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClientResponseDTO createClient(@Valid @RequestBody ClientRequestDTO request) {
        return clientService.create(request);
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ClientResponseDTO findById(@PathVariable Long id) {
        return clientService.findById(id);
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public List<ClientResponseDTO> findAll() {
        return clientService.findAll();
    }

    @PutMapping
    @ResponseStatus(HttpStatus.OK)
    public ClientResponseDTO updateClient(@Valid @RequestBody ClientUpdateRequestDTO request) {
        return clientService.update(request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteClient(@PathVariable Long id) {
        clientService.delete(id);
    }
}
