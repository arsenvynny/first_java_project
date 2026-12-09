package service.impl;

import jakarta.persistence.EntityNotFoundException;
import domain.Client;
import dto.request.ClientRequestDTO;
import dto.request.ClientUpdateRequestDTO;
import dto.response.ClientResponseDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import mapper.ClientMapper;
import repository.ClientRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClientServiceImplTest {
    @Mock
    private ClientRepository repository;
    private ClientServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ClientServiceImpl(repository, new ClientMapper());
    }

    @Test
    void create_whenNamesHaveSurroundingSpaces_savesStrippedClientAndReturnsDto() {
        when(repository.save(any(Client.class))).thenAnswer(invocation -> {
            Client saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        ClientResponseDTO created = service.create(new ClientRequestDTO("   Ada  ", "  Lovelace "));

        assertEquals(new ClientResponseDTO(1L, "Ada", "Lovelace"), created);
        ArgumentCaptor<Client> saved = ArgumentCaptor.forClass(Client.class);
        verify(repository).save(saved.capture());
        assertEquals("Ada", saved.getValue().getName());
        assertEquals("Lovelace", saved.getValue().getSurName());
    }

    @Test
    void update_whenClientExists_changesStrippedNamesAndReturnsDto() {
        Client client = new Client(5L, "Ada", "Lovelace");
        when(repository.findById(5L)).thenReturn(Optional.of(client));

        ClientResponseDTO updated = service.update(new ClientUpdateRequestDTO(5L, " Grace ", " Hopper "));

        assertEquals(new ClientResponseDTO(5L, "Grace", "Hopper"), updated);
        assertEquals("Grace", client.getName());
        assertEquals("Hopper", client.getSurName());
        verify(repository).save(client);
    }

    @Test
    void update_whenClientDoesNotExist_rejectsUpdate() {
        when(repository.findById(4L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> service.update(new ClientUpdateRequestDTO(4L, "Ada", "Lovelace")));
    }

    @Test
    void findAllFindByIdAndDelete_whenClientsExist_returnDtosAndDeleteEntity() {
        Client client = new Client(2L, "Ada", "Lovelace");
        when(repository.findById(2L)).thenReturn(Optional.of(client));
        when(repository.findAll()).thenReturn(List.of(client));
        ClientResponseDTO expected = new ClientResponseDTO(2L, "Ada", "Lovelace");

        assertEquals(expected, service.findById(2L));
        assertEquals(List.of(expected), service.findAll());
        service.delete(2L);

        verify(repository).delete(client);
    }

    @Test
    void findByIdAndDelete_whenClientDoesNotExist_throwException() {
        when(repository.findById(8L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> service.findById(8L));
        assertThrows(EntityNotFoundException.class, () -> service.delete(8L));
        verify(repository, never()).delete(any());
    }
}
