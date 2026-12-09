package manager.impl;

import jakarta.persistence.EntityNotFoundException;
import domain.*;
import dto.request.AssignMechanicRequestDTO;
import dto.request.CarRequestDTO;
import dto.request.OrderRequestDTO;
import dto.request.WorkRequestDTO;
import dto.response.CarResponseDTO;
import dto.response.OrderResponseDTO;
import dto.response.WorkResponseDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import mapper.*;
import pricing.OrderPriceInfo;
import pricing.PricePolicy;
import repository.ClientRepository;
import service.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RepairOrderManagerImplTest {
    private static final Long ORDER_ID = 10L;
    private static final Long WORK_ID = 20L;

    @Mock
    private PricePolicy pricePolicy;
    @Mock
    private CarService carService;
    @Mock
    private ClientRepository clientRepository;
    @Mock
    private EventService eventService;
    @Mock
    private MechanicService mechanicService;
    @Mock
    private OrderService orderService;
    @Mock
    private WorkService workService;
    // Real mappers: the manager returns DTOs built from the entities it changed.
    @Spy
    private WorkMapper workMapper = new WorkMapper();
    @Spy
    private CarMapper carMapper = new CarMapper(new ClientMapper());
    @Spy
    private OrderMapper orderMapper =
            new OrderMapper(carMapper, new MechanicMapper(), workMapper, new EventMapper());
    @InjectMocks
    private RepairOrderManagerImpl manager;

    private Order order;

    @BeforeEach
    void setUp() {
        order = new Order();
        order.setId(ORDER_ID);
        order.setPriority(Priority.NORMAL);
        lenient().when(orderService.findById(ORDER_ID)).thenReturn(order);
        lenient().when(eventService.record(any(), any(), any())).thenAnswer(invocation -> {
            Event event = new Event();
            event.setOrder(invocation.getArgument(0));
            event.setType(invocation.getArgument(1));
            event.setDescription(invocation.getArgument(2));
            return event;
        });
    }

    @Test
    void createCar_whenOwnerExists_savesCarWithOwnerAndReturnsDto() {
        Client owner = new Client(7L, "Ada", "Lovelace");
        when(clientRepository.findById(7L)).thenReturn(Optional.of(owner));
        when(carService.create(any(Car.class))).thenAnswer(invocation -> {
            Car saved = invocation.getArgument(0);
            saved.setId(3L);
            return saved;
        });

        CarResponseDTO created = manager.createCar(carRequest(7L));

        assertEquals(3L, created.id());
        assertEquals("Honda", created.mark());
        assertEquals("1HGCM82633A004352", created.vinCode());
        assertEquals(7L, created.owner().id());
        ArgumentCaptor<Car> saved = ArgumentCaptor.forClass(Car.class);
        verify(carService).create(saved.capture());
        assertSame(owner, saved.getValue().getOwner());
    }

    @Test
    void createCar_whenOwnerDoesNotExist_rejectsBeforeSavingCar() {
        when(clientRepository.findById(7L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> manager.createCar(carRequest(7L)));

        verifyNoInteractions(carService);
    }

    @Test
    void createOrder_whenCarExists_persistsOrderAndEventAndReturnsDto() {
        Car car = new Car();
        car.setId(1L);
        when(carService.findById(1L)).thenReturn(car);
        when(orderService.create(any(Order.class))).thenAnswer(invocation -> {
            Order created = invocation.getArgument(0);
            created.setId(ORDER_ID);
            return created;
        });

        OrderResponseDTO created = manager.createOrder(new OrderRequestDTO(1L, Priority.URGED));

        assertEquals(ORDER_ID, created.id());
        assertEquals(1L, created.car().id());
        assertEquals(Priority.URGED, created.priority());
        assertEquals(OrderStatus.CREATED, created.status());
        assertEquals(1, created.events().size());
        ArgumentCaptor<Order> saved = ArgumentCaptor.forClass(Order.class);
        verify(orderService).create(saved.capture());
        assertSame(car, saved.getValue().getCar());
        verify(eventService).record(saved.getValue(), EventType.CREATED_ORDER, "Repair order created");
    }

    @Test
    void addWorks_whenOrderIsNotDiagnosed_rejectsAddition() {
        order.setStatus(OrderStatus.CREATED);

        assertThrows(IllegalStateException.class, () -> manager.addWorks(ORDER_ID, List.of(work("Oil change"))));

        verifyNoInteractions(workService);
    }

    @Test
    void addWorks_whenOrderIsDiagnosed_persistsWorksAndRecordsEvents() {
        order.setStatus(OrderStatus.DIAGNOSED);
        long[] nextId = {21L};
        when(workService.create(any(Work.class))).thenAnswer(invocation -> {
            Work saved = invocation.getArgument(0);
            saved.setId(nextId[0]++);
            return saved;
        });

        OrderResponseDTO result = manager.addWorks(ORDER_ID, List.of(work("Oil change"), work("New battery")));

        assertEquals(List.of("Oil change", "New battery"),
                order.getWorks().stream().map(Work::getDescription).toList());
        assertTrue(order.getWorks().stream().allMatch(work -> work.getOrder() == order));
        assertEquals(2, result.works().size());
        assertEquals(ORDER_ID, result.works().get(0).orderId());
        verify(eventService).record(order, EventType.WORK_ADDED, "Work 21 added to repair order");
        verify(eventService).record(order, EventType.WORK_ADDED, "Work 22 added to repair order");
    }

    // ---------- diagnose ----------

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "CREATED")
    void diagnose_whenOrderIsNotCreated_rejects(OrderStatus status) {
        order.setStatus(status);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> manager.diagnose(ORDER_ID));

        assertEquals("Diagnosis can only be performed on newly created orders", ex.getMessage());
        assertEquals(status, order.getStatus());
    }

    @Test
    void diagnose_whenOrderIsCreated_updatesStateAndRecordsEvent() {
        order.setStatus(OrderStatus.CREATED);

        OrderResponseDTO result = manager.diagnose(ORDER_ID);

        assertEquals(OrderStatus.DIAGNOSED, order.getStatus());
        assertEquals(OrderStatus.DIAGNOSED, result.status());
        verify(eventService).record(order, EventType.DIAGNOSED_COMPLETED, "Diagnosis completed");
    }

    // ---------- approve ----------

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "DIAGNOSED")
    void approve_whenOrderIsNotDiagnosed_rejects(OrderStatus status) {
        order.setStatus(status);
        order.getWorks().add(new Work());

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> manager.approve(ORDER_ID));

        assertEquals("Only diagnosed orders can be approved", ex.getMessage());
    }

    @Test
    void approve_whenOrderHasNoWorks_rejects() {
        order.setStatus(OrderStatus.DIAGNOSED);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> manager.approve(ORDER_ID));

        assertEquals("At least one work item is required for approval", ex.getMessage());
        assertEquals(OrderStatus.DIAGNOSED, order.getStatus());
    }

    @Test
    void approve_whenOrderIsDiagnosedWithWorks_approvesAndRecordsEvent() {
        order.setStatus(OrderStatus.DIAGNOSED);
        order.getWorks().add(new Work());

        OrderResponseDTO result = manager.approve(ORDER_ID);

        assertEquals(OrderStatus.APPROVED, order.getStatus());
        assertEquals(OrderStatus.APPROVED, result.status());
        verify(eventService).record(order, EventType.APPROVED_ORDER, "Repair order approved");
    }

    // ---------- assignMechanic ----------

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "APPROVED")
    void assignMechanic_whenOrderIsNotApproved_rejects(OrderStatus status) {
        order.setStatus(status);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> manager.assignMechanic(ORDER_ID, mechanicId(4L)));

        assertEquals("A mechanic can only be assigned to an approved order", ex.getMessage());
        verifyNoInteractions(mechanicService);
    }

    @Test
    void assignMechanic_whenMechanicIsAlreadyAssigned_rejects() {
        order.setStatus(OrderStatus.APPROVED);
        Mechanic assigned = new Mechanic();
        order.setMechanic(assigned);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> manager.assignMechanic(ORDER_ID, mechanicId(4L)));

        assertEquals("A mechanic has already been assigned", ex.getMessage());
        assertSame(assigned, order.getMechanic());
    }

    @Test
    void assignMechanic_whenMechanicIsBusy_rejects() {
        order.setStatus(OrderStatus.APPROVED);
        Mechanic busy = mechanic(4L, false, Specialization.CHASSIS);
        when(mechanicService.findById(4L)).thenReturn(busy);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> manager.assignMechanic(ORDER_ID, mechanicId(4L)));

        assertEquals("The mechanic is busy", ex.getMessage());
        assertNull(order.getMechanic());
    }

    @Test
    void assignMechanic_whenMechanicLacksRequiredSpecialization_rejects() {
        order.setStatus(OrderStatus.APPROVED);
        order.getWorks().add(work(Specialization.CHASSIS, false));
        Mechanic electrician = mechanic(5L, true, Specialization.ELECTRICIAN);
        when(mechanicService.findById(5L)).thenReturn(electrician);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> manager.assignMechanic(ORDER_ID, mechanicId(5L)));

        assertEquals("The mechanic does not have the required specialization", ex.getMessage());
        assertNull(order.getMechanic());
        assertTrue(electrician.isAvailable());
    }

    @Test
    void assignMechanic_whenMechanicIsAvailableAndQualified_assignsMechanic() {
        order.setStatus(OrderStatus.APPROVED);
        order.getWorks().add(work(Specialization.CHASSIS, false));
        Mechanic mechanic = mechanic(6L, true, Specialization.CHASSIS);
        when(mechanicService.findById(6L)).thenReturn(mechanic);

        OrderResponseDTO result = manager.assignMechanic(ORDER_ID, mechanicId(6L));

        assertSame(mechanic, order.getMechanic());
        assertFalse(mechanic.isAvailable());
        assertEquals(6L, result.mechanic().id());
        verify(eventService).record(order, EventType.MECHANIC_ASSIGNED, "Mechanic assigned");
    }

    // ---------- makeInProgress ----------

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "APPROVED")
    void makeInProgress_whenOrderIsNotApproved_rejects(OrderStatus status) {
        order.setStatus(status);
        order.setMechanic(new Mechanic());

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> manager.makeInProgress(ORDER_ID));

        assertEquals("Only approved orders can be started", ex.getMessage());
    }

    @Test
    void makeInProgress_whenNoMechanicIsAssigned_rejects() {
        order.setStatus(OrderStatus.APPROVED);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> manager.makeInProgress(ORDER_ID));

        assertEquals("A mechanic must be assigned before work can start", ex.getMessage());
        assertEquals(OrderStatus.APPROVED, order.getStatus());
    }

    @Test
    void makeInProgress_whenOrderIsApprovedAndAssigned_startsWork() {
        order.setStatus(OrderStatus.APPROVED);
        order.setMechanic(new Mechanic());

        OrderResponseDTO result = manager.makeInProgress(ORDER_ID);

        assertEquals(OrderStatus.IN_PROGRESS, order.getStatus());
        assertEquals(OrderStatus.IN_PROGRESS, result.status());
        verify(eventService).record(order, EventType.START_WORKS, "Work started");
    }

    // ---------- markWorkDone ----------

    @Test
    void markWorkDone_whenWorkHasNoOrder_rejects() {
        Work work = work(Specialization.CHASSIS, false);
        when(workService.findById(WORK_ID)).thenReturn(work);

        assertThrows(IllegalStateException.class, () -> manager.markWorkDone(WORK_ID));

        assertFalse(work.isCompleted());
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "IN_PROGRESS")
    void markWorkDone_whenOrderIsNotInProgress_rejects(OrderStatus status) {
        order.setStatus(status);
        Work work = work(Specialization.CHASSIS, false);
        work.setOrder(order);
        when(workService.findById(WORK_ID)).thenReturn(work);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> manager.markWorkDone(WORK_ID));

        assertEquals("Work can only be completed while its order is in progress", ex.getMessage());
        assertFalse(work.isCompleted());
    }

    @Test
    void markWorkDone_whenWorkIsAlreadyCompleted_rejects() {
        order.setStatus(OrderStatus.IN_PROGRESS);
        Work work = work(Specialization.CHASSIS, true);
        work.setOrder(order);
        when(workService.findById(WORK_ID)).thenReturn(work);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> manager.markWorkDone(WORK_ID));

        assertEquals("This work item has already been completed", ex.getMessage());
    }

    @Test
    void markWorkDone_whenOrderIsInProgress_marksWorkCompleted() {
        order.setStatus(OrderStatus.IN_PROGRESS);
        Work work = work(Specialization.CHASSIS, false);
        work.setOrder(order);
        when(workService.findById(WORK_ID)).thenReturn(work);

        WorkResponseDTO result = manager.markWorkDone(WORK_ID);

        assertTrue(work.isCompleted());
        assertTrue(result.completed());
    }

    // ---------- complete ----------

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "IN_PROGRESS")
    void complete_whenOrderIsNotInProgress_rejects(OrderStatus status) {
        order.setStatus(status);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> manager.complete(ORDER_ID));

        assertEquals("Only in-progress orders can be completed", ex.getMessage());
    }

    @Test
    void complete_whenSomeWorkIsNotDone_rejectsAndKeepsMechanicBusy() {
        order.setStatus(OrderStatus.IN_PROGRESS);
        Mechanic mechanic = mechanic(6L, false, Specialization.CHASSIS);
        order.setMechanic(mechanic);
        order.getWorks().addAll(List.of(work(Specialization.CHASSIS, true), work(Specialization.CHASSIS, false)));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> manager.complete(ORDER_ID));

        assertEquals("Not all work items have been completed", ex.getMessage());
        assertEquals(OrderStatus.IN_PROGRESS, order.getStatus());
        assertFalse(mechanic.isAvailable());
    }

    @Test
    void complete_whenAllWorkIsDone_completesOrderAndReleasesMechanic() {
        order.setStatus(OrderStatus.IN_PROGRESS);
        Mechanic mechanic = mechanic(6L, false, Specialization.CHASSIS);
        order.setMechanic(mechanic);
        order.getWorks().add(work(Specialization.CHASSIS, true));
        when(pricePolicy.getTotalPrice(any(OrderPriceInfo.class))).thenReturn(new BigDecimal("125.00"));

        OrderResponseDTO result = manager.complete(ORDER_ID);

        assertEquals(OrderStatus.COMPLETED, order.getStatus());
        assertTrue(mechanic.isAvailable());
        assertEquals(new BigDecimal("125.00"), order.getFinalCost());
        assertEquals(new BigDecimal("125.00"), result.finalCost());
        assertNotNull(order.getCompletedAt());
        verify(eventService).record(order, EventType.COMPLETED_ALL_WORKS, "Repair order completed");
    }

    // ---------- cancel ----------

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"COMPLETED", "CANCELLED"})
    void cancel_whenOrderIsFinished_rejects(OrderStatus status) {
        order.setStatus(status);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> manager.cancel(ORDER_ID));

        assertEquals("This order cannot be cancelled", ex.getMessage());
        verifyNoInteractions(workService);
    }

    @Test
    void cancel_whenSomeWorksAreCompleted_unlinksOthersAndPricesCompletedWork() {
        order.setStatus(OrderStatus.IN_PROGRESS);
        Mechanic mechanic = new Mechanic();
        mechanic.setAvailable(false);
        order.setMechanic(mechanic);
        Work done = new Work();
        done.setCompleted(true);
        done.setWorkCost(new BigDecimal("80.00"));
        done.setAutoPartsCost(new BigDecimal("20.00"));
        Work pending = new Work();
        pending.setId(30L);
        pending.setCompleted(false);
        order.getWorks().addAll(List.of(done, pending));
        when(pricePolicy.getTotalPrice(any(OrderPriceInfo.class))).thenReturn(new BigDecimal("120.00"));

        OrderResponseDTO result = manager.cancel(ORDER_ID);

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        assertEquals(OrderStatus.CANCELLED, result.status());
        assertTrue(mechanic.isAvailable());
        assertFalse(order.getWorks().contains(pending));
        assertNull(pending.getOrder());
        assertEquals(new BigDecimal("120.00"), order.getFinalCost());
        verify(workService).delete(30L);
        ArgumentCaptor<OrderPriceInfo> priceInfo = ArgumentCaptor.forClass(OrderPriceInfo.class);
        verify(pricePolicy).getTotalPrice(priceInfo.capture());
        assertEquals(new BigDecimal("80.00"), priceInfo.getValue().workPrice());
        assertEquals(new BigDecimal("20.00"), priceInfo.getValue().partsPrice());
    }

    @Test
    void cancel_whenNoWorksAreCompleted_deletesWorksAndSetsZeroCost() {
        order.setStatus(OrderStatus.DIAGNOSED);
        Work pending = new Work();
        pending.setId(31L);
        order.getWorks().add(pending);

        manager.cancel(ORDER_ID);

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        assertTrue(order.getWorks().isEmpty());
        verify(workService).delete(31L);
        assertEquals(BigDecimal.ZERO, order.getFinalCost());
        verifyNoInteractions(pricePolicy);
        verify(eventService).record(order, EventType.CANCELLED_ORDER, "Repair order cancelled");
    }

    @Test
    void getOrderPrices_whenWorksExist_aggregatesCostsAndAppliesCommercialPolicy() {
        Work first = new Work();
        first.setWorkCost(new BigDecimal("30.00"));
        first.setAutoPartsCost(new BigDecimal("12.50"));
        Work second = new Work();
        second.setWorkCost(new BigDecimal("20.00"));
        second.setAutoPartsCost(new BigDecimal("7.50"));
        order.setPriority(Priority.URGED);
        order.getWorks().addAll(List.of(first, second));
        when(pricePolicy.getTotalPrice(any(OrderPriceInfo.class))).thenReturn(new BigDecimal("100.00"));

        assertEquals(new BigDecimal("70.00"), manager.getTotalOrderPrice(ORDER_ID));
        assertEquals(new BigDecimal("100.00"), manager.getCommercialOrderPrice(ORDER_ID));

        ArgumentCaptor<OrderPriceInfo> info = ArgumentCaptor.forClass(OrderPriceInfo.class);
        verify(pricePolicy).getTotalPrice(info.capture());
        assertEquals(new BigDecimal("50.00"), info.getValue().workPrice());
        assertEquals(new BigDecimal("20.00"), info.getValue().partsPrice());
        assertTrue(info.getValue().isUrgent());
    }

    @Test
    void getOrderPrices_whenOrderIsEmpty_returnsZeroAndNonUrgentPolicyInput() {
        when(pricePolicy.getTotalPrice(any(OrderPriceInfo.class))).thenReturn(BigDecimal.ZERO);

        assertEquals(BigDecimal.ZERO, manager.getTotalOrderPrice(ORDER_ID));
        assertEquals(BigDecimal.ZERO, manager.getCommercialOrderPrice(ORDER_ID));

        verify(pricePolicy).getTotalPrice(new OrderPriceInfo(BigDecimal.ZERO, BigDecimal.ZERO, false));
    }

    private static CarRequestDTO carRequest(Long ownerId) {
        return new CarRequestDTO(ownerId, "Honda", "Civic", 2020, "1HGCM82633A004352");
    }

    private static WorkRequestDTO work(String description) {
        return new WorkRequestDTO(description, new BigDecimal("50.00"), new BigDecimal("10.00"),
                Specialization.ENGINE_REPAIR);
    }

    private static AssignMechanicRequestDTO mechanicId(Long id) {
        return new AssignMechanicRequestDTO(id);
    }

    private static Mechanic mechanic(Long id, boolean available, Specialization specialization) {
        Mechanic mechanic = new Mechanic();
        mechanic.setId(id);
        mechanic.setAvailable(available);
        mechanic.setSpecializationList(List.of(specialization));
        return mechanic;
    }

    private static Work work(Specialization specialization, boolean completed) {
        Work work = new Work();
        work.setSpecialization(specialization);
        work.setCompleted(completed);
        work.setWorkCost(new BigDecimal("50.00"));
        work.setAutoPartsCost(new BigDecimal("10.00"));
        return work;
    }
}
