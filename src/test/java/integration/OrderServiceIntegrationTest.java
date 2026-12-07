package integration;

import domain.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import service.OrderService;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class OrderServiceIntegrationTest extends IntegrationTestBase {

    @Autowired
    private OrderService orderService;

    @Test
    @DisplayName("create - persists a new order in CREATED status")
    void create_whenOrderIsValid_orderIsPersisted() {
        // Given
        Car car = saveCar();
        Order order = new Order();
        order.setCar(car);
        order.setPriority(Priority.URGED);
        order.setStatus(OrderStatus.APPROVED);

        // When
        Order created = orderService.create(order);

        // Then
        assertNotNull(created.getId());
        assertEquals(OrderStatus.CREATED, created.getStatus());

        inTransaction(() -> {
            Order fromDb = orderRepository.findById(created.getId()).orElseThrow();
            assertEquals(OrderStatus.CREATED, fromDb.getStatus(), "a new order always starts as CREATED");
            assertEquals(Priority.URGED, fromDb.getPriority());
            assertEquals(car.getId(), fromDb.getCar().getId());
            assertNull(fromDb.getMechanic());
            assertTrue(fromDb.getWorks().isEmpty());
            assertEquals(0L, fromDb.getVersion());
        });
    }

    @Test
    @DisplayName("update - saves the new priority to DB")
    void update_whenOrderExists_newPriorityIsPersisted() {
        // Given
        Order order = saveOrder(OrderStatus.CREATED, Priority.NORMAL);
        order.setPriority(Priority.URGED);

        // When
        Order updated = orderService.update(order);

        // Then
        assertEquals(Priority.URGED, updated.getPriority());

        Order fromDb = orderRepository.findById(order.getId()).orElseThrow();
        assertEquals(Priority.URGED, fromDb.getPriority());
    }

    @Test
    @DisplayName("delete - removes the order and its events, keeps its works unlinked")
    void delete_whenOrderHasWorksAndEvents_orderAndEventsAreRemoved() {
        // Given
        Order order = saveOrder(OrderStatus.DIAGNOSED, Priority.NORMAL);
        Work work = saveWork(order, "50.00", "30.00", Specialization.CHASSIS, false);
        Event event = new Event();
        event.setOrder(order);
        event.setType(EventType.CREATED_ORDER);
        event.setDescription("Repair order created");
        event.setTime(LocalDateTime.now());
        eventRepository.saveAndFlush(event);

        // When
        orderService.delete(order.getId());

        // Then
        assertFalse(orderRepository.existsById(order.getId()));
        assertEquals(0, eventRepository.count());

        Work workFromDb = workRepository.findById(work.getId()).orElseThrow();
        assertNull(workFromDb.getOrder(), "the work item stays, but is no longer linked to an order");
    }

    @Test
    @DisplayName("delete - deleting an already deleted order throws an exception")
    void delete_whenOrderAlreadyDeleted_throwsIllegalArgument() {
        // Given
        Long id = saveOrder(OrderStatus.CREATED, Priority.NORMAL).getId();
        orderService.delete(id);

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> orderService.delete(id));
        assertEquals(0, orderRepository.count());
    }

    @Test
    @DisplayName("version - saving an outdated copy of an order fails")
    void save_whenStaleOrderIsSaved_optimisticLockingFailure() {
        // Given
        Long id = saveOrder(OrderStatus.CREATED, Priority.NORMAL).getId();
        Order current = orderService.findById(id);
        Order stale = orderService.findById(id);
        current.setPriority(Priority.URGED);
        orderService.save(current);

        // When / Then
        stale.setPriority(Priority.NORMAL);
        assertThrows(ObjectOptimisticLockingFailureException.class, () -> orderService.save(stale));
    }
}
