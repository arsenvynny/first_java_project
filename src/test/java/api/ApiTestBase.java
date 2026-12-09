package api;

import app.CarServiceDemo;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.Map;

/**
 * Base class for API tests over real HTTP.
 * Starts the real application on a random port and a real PostgreSQL in Docker.
 */
@SpringBootTest(
        classes = CarServiceDemo.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.docker.compose.enabled=false")
public abstract class ApiTestBase {

    // Static container: starts once and lives while the JVM runs, so all test classes
    // share one database (singleton container). @ServiceConnection passes its url/login/password to Spring.
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18");

    static {
        POSTGRES.start();
    }

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // HTTP client that calls the running application over real HTTP
    protected RestTestClient client;

    private int vinCounter;

    @BeforeEach
    void setUp() {
        client = RestTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();

        // The request runs in the server's own transaction, so @Transactional in the test
        // cannot roll it back. Every test starts with empty tables instead.
        jdbcTemplate.execute("TRUNCATE events, works, orders, mechanic_specializations, mechanics, cars, clients"
                + " RESTART IDENTITY CASCADE");
    }

    // Short helpers: each test reads as "request -> expected status and body"

    protected ResponseSpec post(String uri, String json) {
        return client.post().uri(uri).contentType(MediaType.APPLICATION_JSON).body(json).exchange();
    }

    protected ResponseSpec put(String uri, String json) {
        return client.put().uri(uri).contentType(MediaType.APPLICATION_JSON).body(json).exchange();
    }

    protected ResponseSpec get(String uri) {
        return client.get().uri(uri).exchange();
    }

    protected ResponseSpec delete(String uri) {
        return client.delete().uri(uri).exchange();
    }

    // Test data is created through the API itself, so the tests use no beans of the application

    protected long createClient() {
        return idOf(post("/api/v1/clients", """
                {"name": "Ivan", "surname": "Petrenko"}
                """));
    }

    protected long createCar(long ownerId, String vinCode) {
        return idOf(post("/api/v1/cars", """
                {"ownerId": %d, "mark": "Toyota", "model": "Corolla", "year": 2018, "vinCode": "%s"}
                """.formatted(ownerId, vinCode)));
    }

    protected long createMechanic(String... specializations) {
        return idOf(post("/api/v1/mechanics", """
                {"name": "Oleh", "specializations": ["%s"]}
                """.formatted(String.join("\", \"", specializations))));
    }

    protected long createOrder(long carId) {
        return idOf(post("/api/v1/orders", """
                {"carId": %d, "priority": "NORMAL"}
                """.formatted(carId)));
    }

    /** An order with its own client and car, so a test needs only one line of setup. */
    protected long createOrder() {
        String uniqueVin = "JTDBR32E7200%05d".formatted(++vinCounter);
        return createOrder(createCar(createClient(), uniqueVin));
    }

    // Order workflow: POST /api/v1/orders/{id}/{action} without a body

    protected ResponseSpec action(long orderId, String action) {
        return client.post().uri("/api/v1/orders/{id}/{action}", orderId, action).exchange();
    }

    /** Adds one work item: 500 for the work and 300 for the parts. */
    protected ResponseSpec addWork(long orderId, String specialization) {
        return post("/api/v1/orders/" + orderId + "/works", """
                [{"description": "Repair", "workCost": 500, "autoPartsCost": 300, "specialization": "%s"}]
                """.formatted(specialization));
    }

    protected ResponseSpec assignMechanic(long orderId, long mechanicId) {
        return post("/api/v1/orders/" + orderId + "/mechanic", """
                {"mechanicId": %d}
                """.formatted(mechanicId));
    }

    /** Diagnosed order with one CHASSIS work item, approved and ready for a mechanic. */
    protected long approvedOrder() {
        long orderId = createOrder();
        action(orderId, "diagnose").expectStatus().isOk();
        addWork(orderId, "CHASSIS").expectStatus().isOk();
        action(orderId, "approve").expectStatus().isOk();
        return orderId;
    }

    /** Approved order with the given mechanic assigned and the work started. */
    protected long orderInProgress(long mechanicId) {
        long orderId = approvedOrder();
        assignMechanic(orderId, mechanicId).expectStatus().isOk();
        action(orderId, "start").expectStatus().isOk();
        return orderId;
    }

    @SuppressWarnings("unchecked")
    private static long idOf(ResponseSpec response) {
        Map<String, Object> body = response.expectStatus().isCreated()
                .expectBody(Map.class)
                .returnResult()
                .getResponseBody();
        return ((Number) body.get("id")).longValue();
    }
}
