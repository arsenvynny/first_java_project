package api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MechanicApiTest extends ApiTestBase {

    @Test
    void createMechanic_returns201AvailableMechanic_thenGetReturnsIt() {
        // 1. Create a mechanic: a new mechanic is always available
        post("/api/v1/mechanics", """
                {"name": " Oleh ", "specializations": ["ENGINE_REPAIR", "CHASSIS"]}
                """)
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo(1)
                .jsonPath("$.name").isEqualTo("Oleh")
                .jsonPath("$.available").isEqualTo(true)
                .jsonPath("$.specializations.length()").isEqualTo(2);

        // 2. The same mechanic is returned by id
        get("/api/v1/mechanics/1")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Oleh");
    }

    // Blank name, no specializations, unknown and null specialization, broken JSON
    @ParameterizedTest
    @ValueSource(strings = {
            """
            {"name": "", "specializations": ["CHASSIS"]}
            """,
            """
            {"name": "Oleh", "specializations": []}
            """,
            """
            {"name": "Oleh", "specializations": ["PAINTER"]}
            """,
            """
            {"name": "Oleh", "specializations": [null]}
            """,
            """
            {"name": "Oleh", "specializations": [
            """
    })
    void createMechanic_withInvalidBody_returns400ProblemJson(String invalidJson) {
        post("/api/v1/mechanics", invalidJson)
                .expectStatus().isBadRequest()
                .expectHeader().contentTypeCompatibleWith("application/problem+json");
    }

    @Test
    void createMechanic_whenSpecializationRepeats_returns400() {
        post("/api/v1/mechanics", """
                {"name": "Oleh", "specializations": ["CHASSIS", "CHASSIS"]}
                """)
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.message").isEqualTo("Mechanic specializations must be unique");
    }

    @Test
    void getMechanic_whenMechanicDoesNotExist_returns404() {
        get("/api/v1/mechanics/999")
                .expectStatus().isNotFound();
    }

    @Test
    void getAllMechanics_returnsEveryMechanic() {
        createMechanic("CHASSIS");
        createMechanic("ELECTRICIAN");

        get("/api/v1/mechanics")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2);
    }

    @Test
    void updateMechanic_returns200WithNewNameAndSpecializations() {
        long id = createMechanic("CHASSIS");

        put("/api/v1/mechanics", """
                {"id": %d, "name": " Oleh Bondar ", "specializations": ["ELECTRICIAN"]}
                """.formatted(id))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Oleh Bondar")
                .jsonPath("$.specializations[0]").isEqualTo("ELECTRICIAN")
                .jsonPath("$.available").isEqualTo(true);
    }

    @Test
    void updateMechanic_whenMechanicDoesNotExist_returns404() {
        put("/api/v1/mechanics", """
                {"id": 999, "name": "Oleh", "specializations": ["CHASSIS"]}
                """)
                .expectStatus().isNotFound();
    }

    @Test
    void deleteMechanic_returns204_thenGetReturns404() {
        long id = createMechanic("CHASSIS");

        delete("/api/v1/mechanics/" + id)
                .expectStatus().isNoContent();

        get("/api/v1/mechanics/" + id)
                .expectStatus().isNotFound();
    }

    @Test
    void deleteMechanic_whenMechanicDoesNotExist_returns404() {
        delete("/api/v1/mechanics/999")
                .expectStatus().isNotFound();
    }
}
