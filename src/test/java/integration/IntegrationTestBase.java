package integration;

import app.CarServiceDemo;
import domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;
import repository.*;
import runner.ConsoleRunner;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Common setup for integration tests: the real Spring context and a real PostgreSQL database
 * in a Testcontainers container. Every test starts with empty tables.
 * <p>
 * Tests call one service or manager method and then read the result back from the database
 * to check what was actually saved.
 */
@SpringBootTest(
        classes = CarServiceDemo.class,
        properties = {
                "spring.docker.compose.enabled=false",
                "spring.jpa.show-sql=false"
        })
@Import(PostgresContainerConfig.class)
abstract class IntegrationTestBase {
    private static final AtomicInteger VIN_COUNTER = new AtomicInteger();

    // The console menu would wait for keyboard input, so it is replaced with a mock.
    @MockitoBean
    private ConsoleRunner consoleRunner;

    @Autowired
    protected JdbcTemplate jdbcTemplate;
    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    protected ClientRepository clientRepository;
    @Autowired
    protected CarRepository carRepository;
    @Autowired
    protected MechanicRepository mechanicRepository;
    @Autowired
    protected OrderRepository orderRepository;
    @Autowired
    protected WorkRepository workRepository;
    @Autowired
    protected EventRepository eventRepository;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute("TRUNCATE events, works, orders, mechanic_specializations, mechanics, cars, clients"
                + " RESTART IDENTITY CASCADE");
    }

    /**
     * Runs the checks in a new transaction, so lazy relations (owner, works, specializations)
     * are loaded from the database and not taken from memory.
     */
    protected void inTransaction(Runnable checks) {
        transactionTemplate.executeWithoutResult(status -> checks.run());
    }

    // ---- test data, saved directly through repositories --------------------------------------

    protected Client saveClient(String name, String surname) {
        return clientRepository.saveAndFlush(new Client(null, name, surname));
    }

    protected Car saveCar(Client owner) {
        return carRepository.saveAndFlush(new Car(null, "Civic", "Honda", 2020, owner, nextVin()));
    }

    protected Car saveCar() {
        return saveCar(saveClient("Ada", "Lovelace"));
    }

    protected Mechanic saveMechanic(String name, Specialization... specializations) {
        Mechanic mechanic = new Mechanic();
        mechanic.setName(name);
        mechanic.setSpecializationList(List.of(specializations));
        return mechanicRepository.saveAndFlush(mechanic);
    }

    protected Order saveOrder(OrderStatus status, Priority priority) {
        Order order = new Order();
        order.setCar(saveCar());
        order.setPriority(priority);
        order.setStatus(status);
        return orderRepository.saveAndFlush(order);
    }

    protected Work saveWork(Order order, String workCost, String partsCost,
                            Specialization specialization, boolean completed) {
        Work work = newWork("Work for " + workCost, workCost, partsCost, specialization);
        work.setOrder(order);
        work.setCompleted(completed);
        return workRepository.saveAndFlush(work);
    }

    protected static Work newWork(String description, String workCost, String partsCost,
                                  Specialization specialization) {
        Work work = new Work();
        work.setDescription(description);
        work.setWorkCost(new BigDecimal(workCost));
        work.setAutoPartsCost(new BigDecimal(partsCost));
        work.setSpecialization(specialization);
        return work;
    }

    /** A unique 17-character VIN. */
    protected static String nextVin() {
        return "TESTVIN%010d".formatted(VIN_COUNTER.incrementAndGet());
    }
}
