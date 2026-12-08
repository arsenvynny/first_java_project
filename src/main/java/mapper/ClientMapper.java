package mapper;

import domain.Client;
import dto.request.ClientRequestDTO;
import dto.response.ClientResponseDTO;

public final class ClientMapper {

    private ClientMapper() {
    }

    public static Client toEntity(ClientRequestDTO dto) {
        Client client = new Client();
        client.setName(dto.name());
        client.setSurName(dto.surname());
        return client;
    }

    public static ClientResponseDTO toDto(Client client) {
        if (client == null) {
            return null;
        }
        return new ClientResponseDTO(client.getId(), client.getName(), client.getSurName());
    }
}
