package integration;

import domain.*;
import dto.request.AssignMechanicRequestDTO;
import dto.request.CarRequestDTO;
import dto.request.OrderRequestDTO;
import dto.request.WorkRequestDTO;
import dto.response.CarResponseDTO;
import dto.response.OrderResponseDTO;
import manager.RepairOrderManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RepairOrderManagerIntegrationTest extends IntegrationTestBase {

    @Autowired
    private RepairOrderManager manager;

    @Test
    @DisplayName("createCar - persists the car linked to the existing owner")
    void createCar_whenOwnerExists_carIsPersistedWithOwner() {
        // Given
        Client owner = saveClient("Ada", "Lovelace");
        CarRequestDTO request = new CarRequestDTO(owner.getId(), "Honda", "Civic", 2020, "1HGCM82633A004352");

        // When
        CarResponseDTO created = manager.createCar(request);

        // Then
        assertNotNull(created.id());
        assertEquals(owner.getId(), created.owner().id());

        inTransaction(() -> {
            Car fromDb = carRepository.findById(created.id()).orElseThrow();
            assertEquals("1HGCM82633A004352", fromDb.getVinCode());
            assertEquals(owner.getId(), fromDb.getOwner().getId());
        });
    }

    @Test
    @DisplayName("createOrder - persists a CREATED order and records an event")
    void createOrder_whenCarExists_orderAndEventArePersisted() {
        // Given
        Car car = saveCar();

        // When
        OrderResponseDTO created = manager.createOrder(new OrderRequestDTO(car.getId(), Priority.URGED));

        // Then
        assertNotNull(created.id());
        assertEquals(OrderStatus.CREATED, created.status());

        Order fromDb = orderRepository.findById(created.id()).orElseThrow();
        assertEquals(OrderStatus.CREATED, fromDb.getStatus());
        assertEquals(Priority.URGED, fromDb.getPriority());
        assertEquals(List.of(EventType.CREATED_ORDER), eventTypes(created.id()));
    }

    @Test
    @DisplayName("diagnose - saves DIAGNOSED status and records an event")
    void diagnose_whenOrderIsCreated_diagnosedStatusIsPersisted() {
        // Given
        Long id = saveOrder(OrderStatus.CREATED, Priority.NORMAL).getId();

        // When
        manager.diagnose(id);

        // Then
        assertEquals(OrderStatus.DIAGNOSED, statusOf(id));
        assertEquals(List.of(EventType.DIAGNOSED_COMPLETED), eventTypes(id));
    }

    @Test
    @DisplayName("addWorks - persists the works linked to the order and records an event for each")
    void addWorks_whenOrderIsDiagnosed_worksArePersistedWithOrder() {
        // Given
        Long id = saveOrder(OrderStatus.DIAGNOSED, Priority.NORMAL).getId();
        List<WorkRequestDTO> works = List.of(
                workRequest("Replace brake pads", "120.00", "80.00", Specialization.CHASSIS),
                workRequest("Replace battery", "20.00", "90.00", Specialization.ELECTRICIAN));

        // When
        manager.addWorks(id, works);

        // Then
        inTransaction(() -> {
            List<String> descriptions = orderRepository.findById(id).orElseThrow().getWorks().stream()
                    .map(Work::getDescription)
                    .toList();
            assertEquals(2, descriptions.size());
            assertTrue(descriptions.containsAll(List.of("Replace brake pads", "Replace battery")));
        });
        assertEquals(List.of(EventType.WORK_ADDED, EventType.WORK_ADDED), eventTypes(id));
    }

    @Test
    @DisplayName("addWorks - one work rejected by DB rolls back the whole call, nothing is saved")
    void addWorks_whenDatabaseRejectsOneWork_nothingIsPersisted() {
        // Given
        Long id = saveOrder(OrderStatus.DIAGNOSED, Priority.NORMAL).getId();
        List<WorkRequestDTO> works = List.of(
                workRequest("Replace brake pads", "120.00", "80.00", Specialization.CHASSIS),
                workRequest(null, "20.00", "0.00", Specialization.CHASSIS)); // description is NOT NULL in DB

        // When / Then
        assertThrows(DataIntegrityViolationException.class, () -> manager.addWorks(id, works));
        assertEquals(0, workRepository.count(), "the whole call runs in one transaction and is rolled back");
        assertTrue(eventTypes(id).isEmpty());
    }

    @Test
    @DisplayName("approve - saves APPROVED status and records an event")
    void approve_whenDiagnosedOrderHasWorks_approvedStatusIsPersisted() {
        // Given
        Order order = saveOrder(OrderStatus.DIAGNOSED, Priority.NORMAL);
        saveWork(order, "120.00", "80.00", Specialization.CHASSIS, false);

        // When
        manager.approve(order.getId());

        // Then
        assertEquals(OrderStatus.APPROVED, statusOf(order.getId()));
        assertEquals(List.of(EventType.APPROVED_ORDER), eventTypes(order.getId()));
    }

    @Test
    @DisplayName("assignMechanic - saves the mechanic on the order and marks the mechanic busy")
    void assignMechanic_whenMechanicHasRequiredSpecialization_mechanicIsAssignedAndBusy() {
        // Given
        Order order = saveOrder(OrderStatus.APPROVED, Priority.NORMAL);
        saveWork(order, "120.00", "80.00", Specialization.CHASSIS, false);
        Mechanic mechanic = saveMechanic("Morgan", Specialization.CHASSIS);

        // When
        manager.assignMechanic(order.getId(), new AssignMechanicRequestDTO(mechanic.getId()));

        // Then
        inTransaction(() -> {
            Order fromDb = orderRepository.findById(order.getId()).orElseThrow();
            assertEquals(mechanic.getId(), fromDb.getMechanic().getId());
        });
        assertFalse(mechanicRepository.findById(mechanic.getId()).orElseThrow().isAvailable());
        assertEquals(List.of(EventType.MECHANIC_ASSIGNED), eventTypes(order.getId()));
    }

    @Test
    @DisplayName("makeInProgress - saves IN_PROGRESS status and records an event")
    void makeInProgress_whenMechanicIsAssigned_inProgressStatusIsPersisted() {
        // Given
        Long id = saveOrderWithMechanic(OrderStatus.APPROVED).getId();

        // When
        manager.makeInProgress(id);

        // Then
        assertEquals(OrderStatus.IN_PROGRESS, statusOf(id));
        assertEquals(List.of(EventType.START_WORKS), eventTypes(id));
    }

    @Test
    @DisplayName("markWorkDone - saves the work item as completed")
    void markWorkDone_whenOrderIsInProgress_workIsPersistedAsCompleted() {
        // Given
        Order order = saveOrderWithMechanic(OrderStatus.IN_PROGRESS);
        Work work = saveWork(order, "120.00", "80.00", Specialization.CHASSIS, false);

        // When
        manager.markWorkDone(work.getId());

        // Then
        assertTrue(workRepository.findById(work.getId()).orElseThrow().isCompleted());
    }

    @Test
    @DisplayName("complete - saves COMPLETED status and final cost, frees the mechanic")
    void complete_whenAllWorksAreDone_finalCostIsPersistedAndMechanicFreed() {
        // Given
        Order order = saveOrderWithMechanic(OrderStatus.IN_PROGRESS);
        saveWork(order, "120.00", "80.00", Specialization.CHASSIS, true);

        // When
        manager.complete(order.getId());

        // Then
        inTransaction(() -> {
            Order fromDb = orderRepository.findById(order.getId()).orElseThrow();
            assertEquals(OrderStatus.COMPLETED, fromDb.getStatus());
            // (120.00 + 80.00) + 30 % profit
            assertEquals(new BigDecimal("260.00"), fromDb.getFinalCost());
            assertNotNull(fromDb.getCompletedAt());
            assertTrue(fromDb.getMechanic().isAvailable());
        });
        assertEquals(List.of(EventType.COMPLETED_ALL_WORKS), eventTypes(order.getId()));
    }

    @Test
    @DisplayName("cancel - deletes unfinished works and charges only for the done ones")
    void cancel_whenSomeWorksAreDone_unfinishedWorksDeletedAndDoneOnesCharged() {
        // Given
        Order order = saveOrderWithMechanic(OrderStatus.IN_PROGRESS);
        Work done = saveWork(order, "80.00", "20.00", Specialization.CHASSIS, true);
        Work unfinished = saveWork(order, "400.00", "100.00", Specialization.CHASSIS, false);

        // When
        manager.cancel(order.getId());

        // Then
        inTransaction(() -> {
            Order fromDb = orderRepository.findById(order.getId()).orElseThrow();
            assertEquals(OrderStatus.CANCELLED, fromDb.getStatus());
            // only the done work: (80.00 + 20.00) + 30 % profit
            assertEquals(new BigDecimal("130.00"), fromDb.getFinalCost());
            assertEquals(List.of(done.getId()), fromDb.getWorks().stream().map(Work::getId).toList());
            assertTrue(fromDb.getMechanic().isAvailable());
        });
        assertFalse(workRepository.existsById(unfinished.getId()));
        assertEquals(List.of(EventType.CANCELLED_ORDER), eventTypes(order.getId()));
    }

    @Test
    @DisplayName("cancel - with nothing done deletes all works and sets the cost to zero")
    void cancel_whenNothingIsDone_allWorksDeletedAndCostIsZero() {
        // Given
        Order order = saveOrder(OrderStatus.DIAGNOSED, Priority.NORMAL);
        saveWork(order, "120.00", "80.00", Specialization.CHASSIS, false);

        // When
        manager.cancel(order.getId());

        // Then
        Order fromDb = orderRepository.findById(order.getId()).orElseThrow();
        assertEquals(OrderStatus.CANCELLED, fromDb.getStatus());
        assertEquals(new BigDecimal("0.00"), fromDb.getFinalCost());
        assertEquals(0, workRepository.count());
    }

    @Test
    @DisplayName("getTotalOrderPrice - sums the work and parts costs saved in DB")
    void getTotalOrderPrice_whenOrderHasWorks_sumOfSavedCosts() {
        // Given
        Order order = saveOrder(OrderStatus.DIAGNOSED, Priority.NORMAL);
        saveWork(order, "120.00", "80.00", Specialization.CHASSIS, false);
        saveWork(order, "20.00", "90.00", Specialization.ELECTRICIAN, false);

        // When
        BigDecimal total = manager.getTotalOrderPrice(order.getId());

        // Then
        assertEquals(new BigDecimal("310.00"), total);
    }

    @Test
    @DisplayName("getCommercialOrderPrice - applies the real pricing rules in their @Order sequence")
    void getCommercialOrderPrice_whenOrderIsUrgent_profitAndUrgentFeeApplied() {
        // Given
        Order order = saveOrder(OrderStatus.DIAGNOSED, Priority.URGED);
        saveWork(order, "120.00", "80.00", Specialization.CHASSIS, false);

        // When
        BigDecimal price = manager.getCommercialOrderPrice(order.getId());

        // Then
        // (120.00 + 80.00) + 30 % profit = 260.00, plus 20 % of the work price (120.00) = 284.00
        assertEquals(new BigDecimal("284.00"), price);
    }

    // ---- helpers -----------------------------------------------------------------------------

    /** An order with a busy CHASSIS mechanic already assigned. */
    private Order saveOrderWithMechanic(OrderStatus status) {
        Mechanic mechanic = saveMechanic("Morgan", Specialization.CHASSIS);
        mechanic.setAvailable(false);
        mechanicRepository.saveAndFlush(mechanic);

        Order order = new Order();
        order.setCar(saveCar());
        order.setPriority(Priority.NORMAL);
        order.setStatus(status);
        order.setMechanic(mechanic);
        return orderRepository.saveAndFlush(order);
    }

    private static WorkRequestDTO workRequest(String description, String workCost, String partsCost,
                                              Specialization specialization) {
        return new WorkRequestDTO(description, new BigDecimal(workCost), new BigDecimal(partsCost), specialization);
    }

    private OrderStatus statusOf(Long orderId) {
        return orderRepository.findById(orderId).orElseThrow().getStatus();
    }

    private List<EventType> eventTypes(Long orderId) {
        return eventRepository.findByOrderIdOrderByTimeAscIdAsc(orderId).stream()
                .map(Event::getType)
                .toList();
    }
}
