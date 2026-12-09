package integration;

import jakarta.persistence.EntityNotFoundException;
import domain.*;
import dto.request.OrderUpdateRequestDTO;
import dto.response.OrderResponseDTO;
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

        // When
        Order created = orderService.create(order);

        // Then
        assertNotNull(created.getId());
        assertEquals(OrderStatus.CREATED, created.getStatus());

        inTransaction(() -> {
            Order fromDb = orderRepository.findById(created.getId()).orElseThrow();
            assertEquals(OrderStatus.CREATED, fromDb.getStatus(), "a new order starts as CREATED by default");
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

        // When
        OrderResponseDTO updated = orderService.update(new OrderUpdateRequestDTO(order.getId(), Priority.URGED));

        // Then
        assertEquals(Priority.URGED, updated.priority());

        Order fromDb = orderRepository.findById(order.getId()).orElseThrow();
        assertEquals(Priority.URGED, fromDb.getPriority());
        assertEquals(OrderStatus.CREATED, fromDb.getStatus());
    }

    @Test
    @DisplayName("update - a completed order cannot be changed, DB keeps the old priority")
    void update_whenOrderIsCompleted_rejectedAndNothingChanges() {
        // Given
        Order order = saveOrder(OrderStatus.COMPLETED, Priority.NORMAL);

        // When / Then
        assertThrows(IllegalStateException.class,
                () -> orderService.update(new OrderUpdateRequestDTO(order.getId(), Priority.URGED)));

        Order fromDb = orderRepository.findById(order.getId()).orElseThrow();
        assertEquals(Priority.NORMAL, fromDb.getPriority());
        assertEquals(OrderStatus.COMPLETED, fromDb.getStatus());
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
    void delete_whenOrderAlreadyDeleted_throwsEntityNotFound() {
        // Given
        Long id = saveOrder(OrderStatus.CREATED, Priority.NORMAL).getId();
        orderService.delete(id);

        // When / Then
        assertThrows(EntityNotFoundException.class, () -> orderService.delete(id));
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
