package integration;

import domain.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import service.EventService;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EventServiceIntegrationTest extends IntegrationTestBase {

    @Autowired
    private EventService eventService;

    @Test
    @DisplayName("record - persists the event with its order and the current time")
    void record_whenOrderIsSaved_eventIsPersisted() {
        // Given
        Order order = saveOrder(OrderStatus.CREATED, Priority.NORMAL);

        // When
        Event recorded = eventService.record(order, EventType.DIAGNOSED_COMPLETED, "Diagnosis completed");

        // Then
        assertNotNull(recorded.getId());

        inTransaction(() -> {
            Event fromDb = eventRepository.findById(recorded.getId()).orElseThrow();
            assertEquals(EventType.DIAGNOSED_COMPLETED, fromDb.getType());
            assertEquals("Diagnosis completed", fromDb.getDescription());
            assertEquals(order.getId(), fromDb.getOrder().getId());
            assertTrue(Duration.between(fromDb.getTime(), LocalDateTime.now()).abs().toSeconds() < 5,
                    "the event time is the moment it was recorded");
        });
    }

    @Test
    @DisplayName("findByOrderId - returns only this order's events, oldest first")
    void findByOrderId_whenSeveralOrdersHaveEvents_onlyThisOrdersEventsInOrder() {
        // Given
        Order order = saveOrder(OrderStatus.CREATED, Priority.NORMAL);
        Order otherOrder = saveOrder(OrderStatus.CREATED, Priority.NORMAL);
        eventService.record(order, EventType.CREATED_ORDER, "Repair order created");
        eventService.record(otherOrder, EventType.CREATED_ORDER, "Repair order created");
        eventService.record(order, EventType.DIAGNOSED_COMPLETED, "Diagnosis completed");

        // When
        List<Event> events = eventService.findByOrderId(order.getId());

        // Then
        assertEquals(List.of(EventType.CREATED_ORDER, EventType.DIAGNOSED_COMPLETED),
                events.stream().map(Event::getType).toList());
    }
}
