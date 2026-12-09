package service.impl;

import jakarta.persistence.EntityNotFoundException;
import domain.*;
import dto.request.OrderUpdateRequestDTO;
import dto.response.OrderResponseDTO;
import mapper.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import repository.OrderRepository;
import repository.WorkRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {
    @Mock
    private OrderRepository orders;
    @Mock
    private WorkRepository works;
    private OrderServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new OrderServiceImpl(orders, works,
                new OrderMapper(new CarMapper(new ClientMapper()), new MechanicMapper(), new WorkMapper(), new EventMapper()));
    }

    @Test
    void create_whenOrderIsNew_persistsOrderInCreatedStatus() {
        Order order = order(null, car(3L), Priority.URGED);
        when(orders.save(order)).thenReturn(order);

        assertSame(order, service.create(order));
        assertEquals(OrderStatus.CREATED, order.getStatus());
        assertTrue(order.getWorks().isEmpty());
        verify(orders).save(order);
    }

    @Test
    void update_whenOrderIsActive_changesOnlyPriority() {
        Car car = car(1L);
        Order existing = order(9L, car, Priority.NORMAL);
        existing.setStatus(OrderStatus.APPROVED);
        Mechanic assigned = new Mechanic();
        existing.setMechanic(assigned);
        Work existingWork = new Work();
        existing.setWorks(new ArrayList<>(List.of(existingWork)));
        when(orders.findById(9L)).thenReturn(Optional.of(existing));

        OrderResponseDTO updated = service.update(new OrderUpdateRequestDTO(9L, Priority.URGED));

        assertEquals(Priority.URGED, updated.priority());
        assertEquals(OrderStatus.APPROVED, updated.status());
        assertSame(car, existing.getCar());
        assertSame(assigned, existing.getMechanic());
        assertEquals(List.of(existingWork), existing.getWorks());
        verify(orders).save(existing);
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"COMPLETED", "CANCELLED"})
    void update_whenOrderIsFinished_rejectsChange(OrderStatus status) {
        Order finished = order(9L, car(1L), Priority.NORMAL);
        finished.setStatus(status);
        when(orders.findById(9L)).thenReturn(Optional.of(finished));

        assertThrows(IllegalStateException.class,
                () -> service.update(new OrderUpdateRequestDTO(9L, Priority.URGED)));

        assertEquals(Priority.NORMAL, finished.getPriority());
        verify(orders, never()).save(any());
    }

    @Test
    void update_whenOrderIsUnknown_rejectsUpdate() {
        when(orders.findById(9L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> service.update(new OrderUpdateRequestDTO(9L, Priority.NORMAL)));

        verify(orders, never()).save(any());
    }

    @Test
    void findByIdFindAllAndDelete_whenOrderHasWorks_detachesWorksBeforeDeleting() {
        Order order = order(5L, car(1L), Priority.NORMAL);
        Work first = new Work();
        first.setOrder(order);
        Work second = new Work();
        second.setOrder(order);
        order.setWorks(new ArrayList<>(List.of(first, second)));
        when(orders.findById(5L)).thenReturn(Optional.of(order));
        when(orders.findAll()).thenReturn(List.of(order));

        assertSame(order, service.findById(5L));
        assertEquals(List.of(order), service.findAll());
        service.delete(5L);

        assertNull(first.getOrder());
        assertNull(second.getOrder());
        verify(works).saveAll(order.getWorks());
        verify(orders).delete(order);
    }

    @Test
    void delete_whenOrderHasNoWorksOrIsMissing_handlesBothCases() {
        Order order = order(7L, car(1L), Priority.NORMAL);
        order.setWorks(new ArrayList<>());
        when(orders.findById(7L)).thenReturn(Optional.of(order));
        service.delete(7L);
        verify(works).saveAll(order.getWorks());
        verify(orders).delete(order);

        when(orders.findById(8L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.findById(8L));
        assertThrows(EntityNotFoundException.class, () -> service.delete(8L));
    }

    private static Order order(Long id, Car car, Priority priority) {
        Order order = new Order();
        order.setId(id);
        order.setCar(car);
        order.setPriority(priority);
        return order;
    }

    private static Car car(Long id) {
        Car car = new Car();
        car.setId(id);
        return car;
    }
}
