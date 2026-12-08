package service.impl;

import domain.Car;
import domain.Client;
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
        service = new CarServiceImpl(cars);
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
        assertThrows(IllegalArgumentException.class, () -> service.update(car(null, client(7L))));
        Car unknown = car(10L, client(7L));
        when(cars.existsById(10L)).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> service.update(unknown));
        verify(cars, never()).save(any());
    }

    @Test
    void update_whenCarHasValidFields_savesIt() {
        Car car = car(10L, client(7L));
        when(cars.existsById(10L)).thenReturn(true);
        when(cars.save(car)).thenReturn(car);

        assertSame(car, service.update(car));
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
        assertThrows(IllegalArgumentException.class, () -> service.findById(9L));
        assertThrows(IllegalArgumentException.class, () -> service.delete(9L));
    }

    @Test
    void createAndUpdate_whenMakeAndModelHaveSurroundingSpaces_stripsThem() {
        Car fresh = new Car(null, "  Civic ", " Honda  ", 2020, client(7L), "12345678901234567");
        when(cars.save(fresh)).thenReturn(fresh);
        service.create(fresh);
        assertEquals("Civic", fresh.getModel());
        assertEquals("Honda", fresh.getMark());

        Car update = new Car(3L, " Accord ", " Honda ", 2021, client(7L), "12345678901234567");
        when(cars.existsById(3L)).thenReturn(true);
        when(cars.save(update)).thenReturn(update);
        service.update(update);
        assertEquals("Accord", update.getModel());
        assertEquals("Honda", update.getMark());
    }

    private static Car car(Long id, Client owner) {
        return new Car(id, "Civic", "Honda", 2020, owner, "12345678901234567");
    }

    private static Client client(Long id) {
        return new Client(id, "Ada", "Lovelace");
    }
}
