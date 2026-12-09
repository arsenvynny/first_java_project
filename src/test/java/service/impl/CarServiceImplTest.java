package service.impl;

import jakarta.persistence.EntityNotFoundException;
import domain.Car;
import domain.Client;
import dto.request.CarUpdateRequestDTO;
import dto.response.CarResponseDTO;
import mapper.CarMapper;
import mapper.ClientMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import repository.CarRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CarServiceImplTest {
    @Mock
    private CarRepository cars;
    private CarServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new CarServiceImpl(cars, new CarMapper(new ClientMapper()));
    }

    @Test
    void create_whenOwnerReferenceHasId_persistsCar() {
        Client owner = client(7L);
        Car car = car(null, client(7L));
        when(cars.save(car)).thenReturn(car);

        assertSame(car, service.create(car));
        assertEquals(owner.getId(), car.getOwner().getId());
        verify(cars).save(car);
    }

    @Test
    void update_whenCarDoesNotExist_rejectsUpdate() {
        when(cars.findById(10L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> service.update(new CarUpdateRequestDTO(10L, "Honda", "Accord", 2021)));

        verify(cars, never()).save(any());
    }

    @Test
    void update_whenCarExists_changesMarkModelYearAndKeepsVinAndOwner() {
        Car car = car(10L, client(7L));
        when(cars.findById(10L)).thenReturn(Optional.of(car));

        CarResponseDTO updated = service.update(new CarUpdateRequestDTO(10L, " Toyota ", " Corolla ", 2022));

        assertEquals("Toyota", updated.mark());
        assertEquals("Corolla", updated.model());
        assertEquals(2022, updated.year());
        assertEquals("12345678901234567", updated.vinCode());
        assertEquals(7L, updated.owner().id());
        verify(cars).save(car);
    }

    @Test
    void findAllFindByIdAndDelete_whenCarsExist_usesRepository() {
        Car car = car(1L, client(2L));
        when(cars.findById(1L)).thenReturn(Optional.of(car));
        when(cars.findAll()).thenReturn(List.of(car));

        assertSame(car, service.findById(1L));
        assertEquals(List.of(car), service.findAll());
        service.delete(1L);
        verify(cars).delete(car);

        when(cars.findById(9L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.findById(9L));
        assertThrows(EntityNotFoundException.class, () -> service.delete(9L));
    }

    @Test
    void create_whenMakeAndModelHaveSurroundingSpaces_stripsThem() {
        Car fresh = new Car(null, "  Civic ", " Honda  ", 2020, client(7L), "12345678901234567");
        when(cars.save(fresh)).thenReturn(fresh);
        service.create(fresh);
        assertEquals("Civic", fresh.getModel());
        assertEquals("Honda", fresh.getMark());
    }

    private static Car car(Long id, Client owner) {
        return new Car(id, "Civic", "Honda", 2020, owner, "12345678901234567");
    }

    private static Client client(Long id) {
        return new Client(id, "Ada", "Lovelace");
    }
}
