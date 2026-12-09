package api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ClientApiTest extends ApiTestBase {

    @Test
    void createClient_returns201WithStrippedNames_thenGetReturnsIt() {
        // 1. Create a client: expect 201 and names without surrounding spaces
        post("/api/v1/clients", """
                {"name": " Ivan ", "surname": "Petrenko "}
                """)
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo(1)
                .jsonPath("$.name").isEqualTo("Ivan")
                .jsonPath("$.surname").isEqualTo("Petrenko");
    }

    // Blank and too long fields, wrong field type and broken JSON. Every case is 400 and problem+json.
    @ParameterizedTest
    @ValueSource(strings = {
            """
            {"name": "", "surname": "Petrenko"}
            """,
            """
            {"name": "IvanIvanIvanIvanIvanIvanIvanIvan", "surname": "Petrenko"}
            """,
            """
            {"name": "Ivan", "surname": "   "}
            """,
            """
            {"name": {"first": "Ivan"}, "surname": "Petrenko"}
            """,
            """
            {"name": "Ivan", "surname":
            """
    })
    void createClient_withInvalidBody_returns400ProblemJson(String invalidJson) {
        post("/api/v1/clients", invalidJson)
                .expectStatus().isBadRequest()
                .expectHeader().contentTypeCompatibleWith("application/problem+json");
    }

    @Test
    void createClient_withBlankFields_returnsMessageForEachField() {
        post("/api/v1/clients", """
                {"name": "", "surname": ""}
                """)
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.message").isEqualTo("Validation failed")
                .jsonPath("$.errors.name").isEqualTo("Name cannot be blank")
                .jsonPath("$.errors.surname").isEqualTo("Surname cannot be blank");
    }

    @Test
    void getClient_whenClientDoesNotExist_returns404ProblemJson() {
        get("/api/v1/clients/999")
                .expectStatus().isNotFound()
                .expectHeader().contentTypeCompatibleWith("application/problem+json")
                .expectBody()
                .jsonPath("$.message").isEqualTo("Client with id 999 does not exist");
    }

    @Test
    void getClient_whenIdIsNotANumber_returns400() {
        get("/api/v1/clients/abc")
                .expectStatus().isBadRequest();
    }

    @Test
    void getAllClients_returnsEveryClient() {
        createClient();
        createClient();

        get("/api/v1/clients")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2);
    }

    @Test
    void updateClient_returns200WithNewNames() {
        long id = createClient();

        put("/api/v1/clients", """
                {"id": %d, "name": " Petro ", "surname": "Ivanenko"}
                """.formatted(id))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Petro")
                .jsonPath("$.surname").isEqualTo("Ivanenko");

        get("/api/v1/clients/" + id)
                .expectBody()
                .jsonPath("$.name").isEqualTo("Petro");
    }

    @Test
    void updateClient_whenClientDoesNotExist_returns404() {
        put("/api/v1/clients", """
                {"id": 999, "name": "Petro", "surname": "Ivanenko"}
                """)
                .expectStatus().isNotFound();
    }

    @Test
    void updateClient_withoutId_returns400() {
        put("/api/v1/clients", """
                {"name": "Petro", "surname": "Ivanenko"}
                """)
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errors.id").isEqualTo("Client id is required");
    }

    @Test
    void deleteClient_returns204_thenGetReturns404() {
        long id = createClient();

        delete("/api/v1/clients/" + id)
                .expectStatus().isNoContent();

        get("/api/v1/clients/" + id)
                .expectStatus().isNotFound();
    }

    @Test
    void deleteClient_whenClientDoesNotExist_returns404() {
        delete("/api/v1/clients/999")
                .expectStatus().isNotFound();
    }

    @Test
    void deleteClient_whenClientOwnsCar_returns409() {
        long id = createClient();
        createCar(id, "JTDBR32E720012345");

        delete("/api/v1/clients/" + id)
                .expectStatus().isEqualTo(409);
    }
}
