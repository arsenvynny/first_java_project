package integration;

import jakarta.persistence.EntityNotFoundException;
import domain.Specialization;
import domain.Work;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import service.WorkService;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class WorkServiceIntegrationTest extends IntegrationTestBase {

    @Autowired
    private WorkService workService;

    @Test
    @DisplayName("create - persists an unfinished work item without an order")
    void create_whenWorkIsValid_workIsPersisted() {
        // Given
        Work work = newWork("Replace brake pads", "120.00", "80.00", Specialization.CHASSIS);

        // When
        Work created = workService.create(work);

        // Then
        assertNotNull(created.getId());
        assertFalse(created.isCompleted());

        Work fromDb = workRepository.findById(created.getId()).orElseThrow();
        assertEquals("Replace brake pads", fromDb.getDescription());
        assertEquals(new BigDecimal("120.00"), fromDb.getWorkCost());
        assertEquals(new BigDecimal("80.00"), fromDb.getAutoPartsCost());
        assertEquals(Specialization.CHASSIS, fromDb.getSpecialization());
        assertFalse(fromDb.isCompleted(), "a new work item is not completed by default");
        assertNull(fromDb.getOrder());
    }

    @Test
    @DisplayName("update - saves the new description, costs and specialization to DB")
    void update_whenWorkExists_newValuesArePersisted() {
        // Given
        Long id = workRepository.saveAndFlush(
                newWork("Oil change", "50.00", "30.00", Specialization.GENERAL_SERVICE)).getId();
        Work changes = newWork("Engine diagnostics", "70.00", "0.00", Specialization.ENGINE_REPAIR);
        changes.setId(id);

        // When
        Work updated = workService.update(changes);

        // Then
        assertEquals("Engine diagnostics", updated.getDescription());

        Work fromDb = workRepository.findById(id).orElseThrow();
        assertEquals("Engine diagnostics", fromDb.getDescription());
        assertEquals(new BigDecimal("70.00"), fromDb.getWorkCost());
        assertEquals(new BigDecimal("0.00"), fromDb.getAutoPartsCost());
        assertEquals(Specialization.ENGINE_REPAIR, fromDb.getSpecialization());
    }

    @Test
    @DisplayName("delete - removes the work item from DB")
    void delete_whenWorkExists_workIsRemoved() {
        // Given
        Long id = workRepository.saveAndFlush(
                newWork("Oil change", "50.00", "30.00", Specialization.GENERAL_SERVICE)).getId();

        // When
        workService.delete(id);

        // Then
        assertFalse(workRepository.existsById(id));
    }

    @Test
    @DisplayName("delete - deleting an already deleted work item throws an exception")
    void delete_whenWorkAlreadyDeleted_throwsEntityNotFound() {
        // Given
        Long id = workRepository.saveAndFlush(
                newWork("Oil change", "50.00", "30.00", Specialization.GENERAL_SERVICE)).getId();
        workService.delete(id);

        // When / Then
        assertThrows(EntityNotFoundException.class, () -> workService.delete(id));
        assertEquals(0, workRepository.count());
    }
}
