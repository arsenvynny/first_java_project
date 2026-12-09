package integration;

import jakarta.persistence.EntityNotFoundException;
import domain.Mechanic;
import dto.request.MechanicUpdateRequestDTO;
import dto.response.MechanicResponseDTO;
import domain.Specialization;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import service.MechanicService;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MechanicServiceIntegrationTest extends IntegrationTestBase {

    @Autowired
    private MechanicService mechanicService;

    @Test
    @DisplayName("create - strips spaces, persists an available mechanic with specializations")
    void create_whenMechanicIsValid_mechanicIsPersisted() {
        // Given
        Mechanic mechanic = new Mechanic();
        mechanic.setName("  Morgan ");
        mechanic.setSpecializationList(List.of(Specialization.CHASSIS, Specialization.ELECTRICIAN));

        // When
        Mechanic created = mechanicService.create(mechanic);

        // Then
        assertNotNull(created.getId());
        assertEquals("Morgan", created.getName());
        assertTrue(created.isAvailable());

        inTransaction(() -> {
            Mechanic fromDb = mechanicRepository.findById(created.getId()).orElseThrow();
            assertEquals("Morgan", fromDb.getName());
            assertTrue(fromDb.isAvailable(), "a new mechanic is available by default");
            assertEquals(List.of(Specialization.CHASSIS, Specialization.ELECTRICIAN),
                    fromDb.getSpecializationList());
        });
    }

    @Test
    @DisplayName("update - strips spaces and saves the new name and specializations to DB")
    void update_whenMechanicExists_newValuesArePersisted() {
        // Given
        Long id = saveMechanic("Morgan", Specialization.CHASSIS).getId();
        MechanicUpdateRequestDTO changes =
                new MechanicUpdateRequestDTO(id, " Morgan Lee ", List.of(Specialization.ENGINE_REPAIR));

        // When
        MechanicResponseDTO updated = mechanicService.update(changes);

        // Then
        assertEquals("Morgan Lee", updated.name());

        inTransaction(() -> {
            Mechanic fromDb = mechanicRepository.findById(id).orElseThrow();
            assertEquals("Morgan Lee", fromDb.getName());
            assertEquals(List.of(Specialization.ENGINE_REPAIR), fromDb.getSpecializationList());
        });
    }

    @Test
    @DisplayName("delete - removes the mechanic and their specializations from DB")
    void delete_whenMechanicExists_mechanicAndSpecializationsAreRemoved() {
        // Given
        Long id = saveMechanic("Morgan", Specialization.CHASSIS).getId();

        // When
        mechanicService.delete(id);

        // Then
        assertFalse(mechanicRepository.existsById(id));
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT count(*) FROM mechanic_specializations WHERE mechanic_id = ?", Integer.class, id));
    }

    @Test
    @DisplayName("delete - deleting an already deleted mechanic throws an exception")
    void delete_whenMechanicAlreadyDeleted_throwsEntityNotFound() {
        // Given
        Long id = saveMechanic("Morgan", Specialization.CHASSIS).getId();
        mechanicService.delete(id);

        // When / Then
        assertThrows(EntityNotFoundException.class, () -> mechanicService.delete(id));
        assertEquals(0, mechanicRepository.count());
    }

    @Test
    @DisplayName("version - saving an outdated copy of a mechanic fails")
    void save_whenStaleMechanicIsSaved_optimisticLockingFailure() {
        // Given
        Long id = saveMechanic("Morgan", Specialization.CHASSIS).getId();
        Mechanic current = mechanicRepository.findById(id).orElseThrow();
        Mechanic stale = mechanicRepository.findById(id).orElseThrow();
        current.setAvailable(false);
        mechanicRepository.save(current);

        // When / Then
        stale.setAvailable(false);
        assertThrows(ObjectOptimisticLockingFailureException.class, () -> mechanicRepository.save(stale));
    }
}
