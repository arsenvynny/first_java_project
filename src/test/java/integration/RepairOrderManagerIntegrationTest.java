package integration;

import app.CarServiceDemo;
import domain.*;
import manager.RepairOrderManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import repository.*;
import runner.ConsoleRunner;
import service.EventService;
import service.OrderService;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        classes = CarServiceDemo.class,
        properties = {
                "spring.docker.compose.enabled=false",
                "spring.jpa.show-sql=false"
        })
@Import(PostgresContainerConfig.class)
class RepairOrderManagerIntegrationTest {

    @Autowired
    private RepairOrderManager manager;
    @Autowired
    private ClientRepository clientRepository;
    @Autowired
    private CarRepository carRepository;
    @Autowired
    private MechanicRepository mechanicRepository;
    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private WorkRepository workRepository;
    @Autowired
    private EventRepository eventRepository;
    @Autowired
    private OrderService orderService;
    @Autowired
    private EventService eventService;

    @MockitoBean
    private ConsoleRunner consoleRunner;

    @BeforeEach
    void cleanDb() {
        eventRepository.deleteAll();
        workRepository.deleteAll();
        orderRepository.deleteAll();
        mechanicRepository.deleteAll();
        carRepository.deleteAll();
        clientRepository.deleteAll();
    }

    @Test
    void complete_whenRepairWorkflowRuns_persistsRelationshipsAndEvents() {
        Car car = createCar();
        Mechanic mechanic = createMechanic();

        Order order = manager.createOrder(car.getId(), Priority.NORMAL);
        manager.diagnose(order.getId());

        Work work = new Work();
        work.setDescription("Replace brake pads");
        work.setWorkCost(new BigDecimal("120.00"));
        work.setAutoPartsCost(new BigDecimal("80.00"));
        work.setSpecialization(Specialization.CHASSIS);

        manager.addWorks(order.getId(), List.of(work));
        manager.approve(order.getId());
        manager.assignMechanic(order.getId(), mechanic.getId());
        manager.makeInProgress(order.getId());
        manager.markWorkDone(work.getId());
        manager.complete(order.getId());

        Order persistedOrder = orderService.findById(order.getId());
        Work persistedWork = workRepository.findById(work.getId()).orElseThrow();
        List<EventType> eventTypes = eventService.findByOrderId(order.getId()).stream()
                .map(Event::getType)
                .toList();

        assertEquals(OrderStatus.COMPLETED, persistedOrder.getStatus());
        assertNotNull(persistedOrder.getCompletedAt());
        assertNotNull(persistedOrder.getFinalCost());
        assertTrue(persistedOrder.getFinalCost().compareTo(BigDecimal.ZERO) > 0);
        assertTrue(persistedWork.isCompleted());
        assertEquals(order.getId(), persistedWork.getOrder().getId());
        assertEquals(List.of(
                EventType.CREATED_ORDER,
                EventType.DIAGNOSED_COMPLETED,
                EventType.WORK_ADDED,
                EventType.APPROVED_ORDER,
                EventType.MECHANIC_ASSIGNED,
                EventType.START_WORKS,
                EventType.COMPLETED_ALL_WORKS), eventTypes);
        assertTrue(manager.getTotalOrderPrice(order.getId()).compareTo(BigDecimal.ZERO) > 0);
        assertTrue(mechanicRepository.findById(mechanic.getId()).orElseThrow().isAvailable());
    }

    @Test
    void save_whenStaleOrderIsUpdated_throwsOptimisticLockingFailure() {
        Order order = manager.createOrder(createCar().getId(), Priority.NORMAL);
        Order current = orderService.findById(order.getId());
        Order stale = orderService.findById(order.getId());

        current.setPriority(Priority.URGED);
        orderService.save(current);

        stale.setPriority(Priority.NORMAL);
        assertThrows(ObjectOptimisticLockingFailureException.class, () -> orderService.save(stale));
    }

    @Test
    void save_whenStaleMechanicIsUpdated_throwsOptimisticLockingFailure() {
        Long mechanicId = createMechanic().getId();
        Mechanic current = mechanicRepository.findById(mechanicId).orElseThrow();
        Mechanic stale = mechanicRepository.findById(mechanicId).orElseThrow();

        current.setAvailable(false);
        mechanicRepository.save(current);

        stale.setAvailable(false);
        assertThrows(ObjectOptimisticLockingFailureException.class, () -> mechanicRepository.save(stale));
    }

    private Car createCar() {
        Client client = clientRepository.saveAndFlush(new Client(null, "Ada", "Lovelace"));
        return carRepository.saveAndFlush(new Car(
                null, "Civic", "Honda", 2024, client, UUID.randomUUID().toString().substring(0, 17)));
    }

    private Mechanic createMechanic() {
        Mechanic mechanic = new Mechanic();
        mechanic.setName("Morgan");
        mechanic.setSpecializationList(List.of(Specialization.CHASSIS));
        return mechanicRepository.saveAndFlush(mechanic);
    }
}