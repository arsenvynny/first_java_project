package api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class OrderApiTest extends ApiTestBase {

    // ---------- CRUD ----------

    @Test
    void createOrder_returns201InCreatedStatus_thenGetReturnsIt() {
        long carId = createCar(createClient(), "JTDBR32E720012345");

        // 1. Create an order: it starts in CREATED with one event
        post("/api/v1/orders", """
                {"carId": %d, "priority": "URGED"}
                """.formatted(carId))
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo(1)
                .jsonPath("$.status").isEqualTo("CREATED")
                .jsonPath("$.priority").isEqualTo("URGED")
                .jsonPath("$.car.id").isEqualTo(carId)
                .jsonPath("$.events[0].type").isEqualTo("CREATED_ORDER");

        // 2. The same order is returned by id
        get("/api/v1/orders/1")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("CREATED");
    }

    // Missing car, missing priority, unknown priority, wrong type and broken JSON
    @ParameterizedTest
    @ValueSource(strings = {
            """
            {"priority": "NORMAL"}
            """,
            """
            {"carId": 1}
            """,
            """
            {"carId": 1, "priority": "SUPER"}
            """,
            """
            {"carId": "first", "priority": "NORMAL"}
            """,
            """
            {"carId": 1, "priority":
            """
    })
    void createOrder_withInvalidBody_returns400ProblemJson(String invalidJson) {
        post("/api/v1/orders", invalidJson)
                .expectStatus().isBadRequest()
                .expectHeader().contentTypeCompatibleWith("application/problem+json");
    }

    @Test
    void createOrder_whenCarDoesNotExist_returns404() {
        post("/api/v1/orders", """
                {"carId": 999, "priority": "NORMAL"}
                """)
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.message").isEqualTo("Car with id 999 does not exist");
    }

    @Test
    void getOrder_whenOrderDoesNotExist_returns404() {
        get("/api/v1/orders/999")
                .expectStatus().isNotFound();
    }

    @Test
    void getAllOrders_returnsEveryOrder() {
        createOrder();
        createOrder();

        get("/api/v1/orders")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2);
    }

    @Test
    void updateOrder_returns200WithNewPriorityAndSameStatus() {
        long id = createOrder();

        put("/api/v1/orders", """
                {"id": %d, "priority": "URGED"}
                """.formatted(id))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.priority").isEqualTo("URGED")
                .jsonPath("$.status").isEqualTo("CREATED");
    }

    @Test
    void updateOrder_whenOrderIsCancelled_returns409() {
        long id = createOrder();
        action(id, "cancel").expectStatus().isOk();

        put("/api/v1/orders", """
                {"id": %d, "priority": "URGED"}
                """.formatted(id))
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.message").isEqualTo("A completed or cancelled order cannot be changed");
    }

    @Test
    void updateOrder_whenOrderDoesNotExist_returns404() {
        put("/api/v1/orders", """
                {"id": 999, "priority": "URGED"}
                """)
                .expectStatus().isNotFound();
    }

    @Test
    void deleteOrder_returns204_thenGetReturns404() {
        long id = createOrder();

        delete("/api/v1/orders/" + id)
                .expectStatus().isNoContent();

        get("/api/v1/orders/" + id)
                .expectStatus().isNotFound();
    }

    @Test
    void deleteOrder_whenOrderDoesNotExist_returns404() {
        delete("/api/v1/orders/999")
                .expectStatus().isNotFound();
    }

    // ---------- Workflow ----------
    // Each action endpoint: 200 with the new status, 409 as problem+json when the step is not allowed.
    // Which rule forbids the step is checked in RepairOrderManagerImplTest.

    @Test
    void diagnose_returns200Diagnosed() {
        long id = createOrder();

        action(id, "diagnose")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("DIAGNOSED")
                .jsonPath("$.events.length()").isEqualTo(2);
    }

    @Test
    void diagnose_whenStepIsNotAllowed_returns409ProblemJson() {
        long id = createOrder();
        action(id, "diagnose").expectStatus().isOk();

        action(id, "diagnose")
                .expectStatus().isEqualTo(409)
                .expectHeader().contentTypeCompatibleWith("application/problem+json")
                .expectBody()
                .jsonPath("$.status").isEqualTo(409)
                .jsonPath("$.message").exists();
    }

    @Test
    void addWorks_returns200WithAddedWorks() {
        long id = createOrder();
        action(id, "diagnose").expectStatus().isOk();

        addWork(id, "CHASSIS")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.works.length()").isEqualTo(1)
                .jsonPath("$.works[0].description").isEqualTo("Repair")
                .jsonPath("$.works[0].orderId").isEqualTo(id);
    }

    @Test
    void addWorks_whenStepIsNotAllowed_returns409ProblemJson() {
        long id = createOrder();

        addWork(id, "CHASSIS")
                .expectStatus().isEqualTo(409)
                .expectHeader().contentTypeCompatibleWith("application/problem+json");
    }

    // Empty list, negative cost, blank description and unknown specialization
    @ParameterizedTest
    @ValueSource(strings = {
            "[]",
            """
            [{"description": "Repair", "workCost": -1, "autoPartsCost": 300, "specialization": "CHASSIS"}]
            """,
            """
            [{"description": "", "workCost": 500, "autoPartsCost": 300, "specialization": "CHASSIS"}]
            """,
            """
            [{"description": "Repair", "workCost": 500, "autoPartsCost": 300, "specialization": "PAINTING"}]
            """
    })
    void addWorks_withInvalidBody_returns400ProblemJson(String invalidJson) {
        long id = createOrder();
        action(id, "diagnose").expectStatus().isOk();

        post("/api/v1/orders/" + id + "/works", invalidJson)
                .expectStatus().isBadRequest()
                .expectHeader().contentTypeCompatibleWith("application/problem+json");
    }

    @Test
    void approve_returns200Approved() {
        long id = createOrder();
        action(id, "diagnose").expectStatus().isOk();
        addWork(id, "CHASSIS").expectStatus().isOk();

        action(id, "approve")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("APPROVED");
    }

    @Test
    void assignMechanic_returns200WithMechanic() {
        long mechanicId = createMechanic("CHASSIS");
        long id = approvedOrder();

        assignMechanic(id, mechanicId)
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.mechanic.id").isEqualTo(mechanicId)
                .jsonPath("$.status").isEqualTo("APPROVED");
    }

    @Test
    void assignMechanic_whenStepIsNotAllowed_returns409ProblemJson() {
        long mechanicId = createMechanic("CHASSIS");
        long id = createOrder();

        assignMechanic(id, mechanicId)
                .expectStatus().isEqualTo(409)
                .expectHeader().contentTypeCompatibleWith("application/problem+json");
    }

    @Test
    void assignMechanic_whenMechanicDoesNotExist_returns404() {
        long id = approvedOrder();

        assignMechanic(id, 999)
                .expectStatus().isNotFound();
    }

    @Test
    void assignMechanic_withoutMechanicId_returns400() {
        long id = approvedOrder();

        post("/api/v1/orders/" + id + "/mechanic", "{}")
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errors.mechanicId").exists();
    }

    @Test
    void start_returns200InProgress() {
        long id = approvedOrder();
        assignMechanic(id, createMechanic("CHASSIS")).expectStatus().isOk();

        action(id, "start")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("IN_PROGRESS");
    }

    @Test
    void complete_returns200Completed() {
        long id = orderInProgress(createMechanic("CHASSIS"));
        client.post().uri("/api/v1/works/1/done").exchange().expectStatus().isOk();

        action(id, "complete")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("COMPLETED")
                .jsonPath("$.finalCost").exists()
                .jsonPath("$.completedAt").exists();
    }

    @Test
    void cancel_returns200Cancelled() {
        long id = createOrder();

        action(id, "cancel")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("CANCELLED");
    }

    @Test
    void cancel_whenStepIsNotAllowed_returns409ProblemJson() {
        long id = createOrder();
        action(id, "cancel").expectStatus().isOk();

        action(id, "cancel")
                .expectStatus().isEqualTo(409)
                .expectHeader().contentTypeCompatibleWith("application/problem+json");
    }

    // A new order is only CREATED: approve, start and complete are not allowed yet
    @ParameterizedTest
    @ValueSource(strings = {"approve", "start", "complete"})
    void action_whenStepIsNotAllowed_returns409ProblemJson(String action) {
        long id = createOrder();

        action(id, action)
                .expectStatus().isEqualTo(409)
                .expectHeader().contentTypeCompatibleWith("application/problem+json");
    }

    @ParameterizedTest
    @ValueSource(strings = {"diagnose", "approve", "start", "complete", "cancel"})
    void action_whenOrderDoesNotExist_returns404(String action) {
        action(999, action)
                .expectStatus().isNotFound();
    }

    // ---------- Price ----------

    @Test
    void getPrice_returnsCommercialPrice() {
        long id = createOrder();
        action(id, "diagnose").expectStatus().isOk();
        addWork(id, "CHASSIS").expectStatus().isOk();

        // 500 work + 300 parts = 800, plus 30% profit = 1040
        get("/api/v1/orders/" + id + "/price")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.orderId").isEqualTo(id)
                .jsonPath("$.price").isEqualTo(1040.0);
    }

    @Test
    void getPrice_whenOrderDoesNotExist_returns404() {
        get("/api/v1/orders/999/price")
                .expectStatus().isNotFound();
    }
}
