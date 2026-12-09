package integration;

import jakarta.persistence.EntityNotFoundException;
import domain.Client;
import dto.request.ClientRequestDTO;
import dto.request.ClientUpdateRequestDTO;
import dto.response.ClientResponseDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import service.ClientService;

import static org.junit.jupiter.api.Assertions.*;

class ClientServiceIntegrationTest extends IntegrationTestBase {

    @Autowired
    private ClientService clientService;

    @Test
    @DisplayName("create - strips spaces and persists the client to DB")
    void create_whenNamesHaveSpaces_clientIsPersistedWithStrippedNames() {
        // Given
        ClientRequestDTO request = new ClientRequestDTO("   Ada  ", "  Lovelace ");

        // When
        ClientResponseDTO created = clientService.create(request);

        // Then
        assertNotNull(created.id());
        assertEquals("Ada", created.name());
        assertEquals("Lovelace", created.surname());

        Client fromDb = clientRepository.findById(created.id()).orElseThrow();
        assertEquals("Ada", fromDb.getName());
        assertEquals("Lovelace", fromDb.getSurName());
        assertEquals("Ada Lovelace", fromDb.getFullName());
    }

    @Test
    @DisplayName("update - strips spaces and saves the new names to DB")
    void update_whenClientExists_newNamesArePersisted() {
        // Given
        Long id = saveClient("Ada", "Lovelace").getId();

        // When
        ClientResponseDTO updated = clientService.update(new ClientUpdateRequestDTO(id, " Augusta ", " King "));

        // Then
        assertEquals("Augusta", updated.name());
        assertEquals("King", updated.surname());

        Client fromDb = clientRepository.findById(id).orElseThrow();
        assertEquals("Augusta", fromDb.getName());
        assertEquals("King", fromDb.getSurName());
    }

    @Test
    @DisplayName("delete - removes a client without cars from DB")
    void delete_whenClientHasNoCars_clientIsRemoved() {
        // Given
        Long id = saveClient("Ada", "Lovelace").getId();

        // When
        clientService.delete(id);

        // Then
        assertFalse(clientRepository.existsById(id));
    }

    @Test
    @DisplayName("delete - deleting an already deleted client throws an exception")
    void delete_whenClientAlreadyDeleted_throwsEntityNotFound() {
        // Given
        Long id = saveClient("Ada", "Lovelace").getId();
        clientService.delete(id);

        // When / Then
        assertThrows(EntityNotFoundException.class, () -> clientService.delete(id));
        assertEquals(0, clientRepository.count());
    }

    @Test
    @DisplayName("delete - DB foreign key keeps a client who still owns a car")
    void delete_whenClientOwnsCar_rejectedByDatabaseAndClientIsKept() {
        // Given
        Client owner = saveClient("Ada", "Lovelace");
        saveCar(owner);

        // When / Then
        assertThrows(DataIntegrityViolationException.class, () -> clientService.delete(owner.getId()));
        assertTrue(clientRepository.existsById(owner.getId()));
    }
}
