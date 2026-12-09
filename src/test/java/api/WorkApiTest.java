package api;

import org.junit.jupiter.api.Test;

/** Works are created through an order, so every test first builds one. */
class WorkApiTest extends ApiTestBase {

    @Test
    void getWork_returns200WithItsOrder() {
        approvedOrder();

        get("/api/v1/works/1")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.description").isEqualTo("Repair")
                .jsonPath("$.specialization").isEqualTo("CHASSIS")
                .jsonPath("$.completed").isEqualTo(false)
                .jsonPath("$.orderId").isEqualTo(1);
    }

    @Test
    void getWork_whenWorkDoesNotExist_returns404() {
        get("/api/v1/works/999")
                .expectStatus().isNotFound();
    }

    @Test
    void getAllWorks_returnsEveryWork() {
        approvedOrder();
        approvedOrder();

        get("/api/v1/works")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2);
    }

    @Test
    void markWorkDone_whenOrderIsInProgress_returns200Completed() {
        orderInProgress(createMechanic("CHASSIS"));

        client.post().uri("/api/v1/works/1/done").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.completed").isEqualTo(true);
    }

    @Test
    void markWorkDone_whenStepIsNotAllowed_returns409ProblemJson() {
        approvedOrder();

        client.post().uri("/api/v1/works/1/done").exchange()
                .expectStatus().isEqualTo(409)
                .expectHeader().contentTypeCompatibleWith("application/problem+json");
    }

    @Test
    void markWorkDone_whenWorkDoesNotExist_returns404() {
        client.post().uri("/api/v1/works/999/done").exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void deleteWork_returns204_thenGetReturns404() {
        approvedOrder();

        delete("/api/v1/works/1")
                .expectStatus().isNoContent();

        get("/api/v1/works/1")
                .expectStatus().isNotFound();
    }

    @Test
    void deleteWork_whenWorkDoesNotExist_returns404() {
        delete("/api/v1/works/999")
                .expectStatus().isNotFound();
    }
}
