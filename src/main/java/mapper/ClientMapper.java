package mapper;

import domain.Client;
import dto.request.ClientRequestDTO;
import dto.response.ClientResponseDTO;
import org.springframework.stereotype.Component;

@Component
public class ClientMapper {

    public Client toEntity(ClientRequestDTO dto) {
        Client client = new Client();
        client.setName(dto.name());
        client.setSurName(dto.surname());
        return client;
    }

    public ClientResponseDTO toDto(Client client) {
        if (client == null) {
            return null;
        }
        return new ClientResponseDTO(client.getId(), client.getName(), client.getSurName());
    }
}
