package integration;

import jakarta.persistence.EntityNotFoundException;
import domain.Car;
import domain.Client;
import dto.request.CarUpdateRequestDTO;
import dto.response.CarResponseDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import service.CarService;

import static org.junit.jupiter.api.Assertions.*;

class CarServiceIntegrationTest extends IntegrationTestBase {

    @Autowired
    private CarService carService;

    @Test
    @DisplayName("create - strips spaces and persists the car linked to its owner")
    void create_whenCarIsValid_carIsPersistedWithOwner() {
        // Given
        Client owner = saveClient("Ada", "Lovelace");
        Car car = new Car(null, "  Civic ", " Honda  ", 2020, owner, "1HGCM82633A004352");

        // When
        Car created = carService.create(car);

        // Then
        assertNotNull(created.getId());
        assertEquals("Civic", created.getModel());
        assertEquals("Honda", created.getMark());

        inTransaction(() -> {
            Car fromDb = carRepository.findById(created.getId()).orElseThrow();
            assertEquals("Civic", fromDb.getModel());
            assertEquals("Honda", fromDb.getMark());
            assertEquals(2020, fromDb.getYear());
            assertEquals("1HGCM82633A004352", fromDb.getVinCode());
            assertEquals(owner.getId(), fromDb.getOwner().getId());
        });
    }

    @Test
    @DisplayName("create - DB unique constraint rejects a second car with the same VIN")
    void create_whenVinIsAlreadyUsed_rejectedByDatabase() {
        // Given
        Client owner = saveClient("Ada", "Lovelace");
        carService.create(new Car(null, "Civic", "Honda", 2020, owner, "1HGCM82633A004352"));
        Car sameVin = new Car(null, "Jazz", "Honda", 2021, owner, "1HGCM82633A004352");

        // When / Then
        assertThrows(DataIntegrityViolationException.class, () -> carService.create(sameVin));
        assertEquals(1, carRepository.count());
    }

    @Test
    @DisplayName("update - strips spaces, saves the new model and year, keeps VIN and owner")
    void update_whenCarExists_newValuesArePersisted() {
        // Given
        Client owner = saveClient("Ada", "Lovelace");
        Car car = saveCar(owner);

        // When
        CarResponseDTO updated = carService.update(new CarUpdateRequestDTO(car.getId(), "Honda", " Accord ", 2022));

        // Then
        assertEquals("Accord", updated.model());

        inTransaction(() -> {
            Car fromDb = carRepository.findById(car.getId()).orElseThrow();
            assertEquals("Accord", fromDb.getModel());
            assertEquals(2022, fromDb.getYear());
            assertEquals(car.getVinCode(), fromDb.getVinCode());
            assertEquals(owner.getId(), fromDb.getOwner().getId());
        });
    }

    @Test
    @DisplayName("delete - removes the car from DB")
    void delete_whenCarExists_carIsRemoved() {
        // Given
        Long id = saveCar().getId();

        // When
        carService.delete(id);

        // Then
        assertFalse(carRepository.existsById(id));
    }

    @Test
    @DisplayName("delete - deleting an already deleted car throws an exception")
    void delete_whenCarAlreadyDeleted_throwsEntityNotFound() {
        // Given
        Long id = saveCar().getId();
        carService.delete(id);

        // When / Then
        assertThrows(EntityNotFoundException.class, () -> carService.delete(id));
        assertEquals(0, carRepository.count());
    }
}
