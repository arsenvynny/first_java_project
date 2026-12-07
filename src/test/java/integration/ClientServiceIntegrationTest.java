package integration;

import domain.Client;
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
        Client client = new Client(null, "   Ada  ", "  Lovelace ");

        // When
        Client created = clientService.create(client);

        // Then
        assertNotNull(created.getId());
        assertEquals("Ada", created.getName());
        assertEquals("Lovelace", created.getSurName());

        Client fromDb = clientRepository.findById(created.getId()).orElseThrow();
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
        Client updated = clientService.update(new Client(id, " Augusta ", " King "));

        // Then
        assertEquals("Augusta", updated.getName());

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
    void delete_whenClientAlreadyDeleted_throwsIllegalArgument() {
        // Given
        Long id = saveClient("Ada", "Lovelace").getId();
        clientService.delete(id);

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> clientService.delete(id));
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
