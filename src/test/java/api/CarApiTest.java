package api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CarApiTest extends ApiTestBase {

    private static final String VIN = "JTDBR32E720012345";

    @Test
    void createCar_returns201WithOwner_thenGetReturnsIt() {
        long ownerId = createClient();

        // 1. Create a car: expect 201 and the owner inside the response
        post("/api/v1/cars", """
                {"ownerId": %d, "mark": " Toyota ", "model": "Corolla", "year": 2018, "vinCode": "%s"}
                """.formatted(ownerId, VIN))
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo(1)
                .jsonPath("$.mark").isEqualTo("Toyota")
                .jsonPath("$.vinCode").isEqualTo(VIN)
                .jsonPath("$.owner.id").isEqualTo(ownerId);

        // 2. The same car is returned by id
        get("/api/v1/cars/1")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.model").isEqualTo("Corolla");
    }

    // Missing owner, blank mark, too old year, short VIN, wrong type and broken JSON
    @ParameterizedTest
    @ValueSource(strings = {
            """
            {"mark": "Toyota", "model": "Corolla", "year": 2018, "vinCode": "JTDBR32E720012345"}
            """,
            """
            {"ownerId": 1, "mark": "", "model": "Corolla", "year": 2018, "vinCode": "JTDBR32E720012345"}
            """,
            """
            {"ownerId": 1, "mark": "Toyota", "model": "Corolla", "year": 1500, "vinCode": "JTDBR32E720012345"}
            """,
            """
            {"ownerId": 1, "mark": "Toyota", "model": "Corolla", "year": 2018, "vinCode": "JTDBR32E72"}
            """,
            """
            {"ownerId": 1, "mark": "Toyota", "model": "Corolla", "year": "new", "vinCode": "JTDBR32E720012345"}
            """,
            """
            {"ownerId": 1, "mark": "Toyota",
            """
    })
    void createCar_withInvalidBody_returns400ProblemJson(String invalidJson) {
        createClient();

        post("/api/v1/cars", invalidJson)
                .expectStatus().isBadRequest()
                .expectHeader().contentTypeCompatibleWith("application/problem+json");
    }

    @Test
    void createCar_whenOwnerDoesNotExist_returns404() {
        post("/api/v1/cars", """
                {"ownerId": 999, "mark": "Toyota", "model": "Corolla", "year": 2018, "vinCode": "%s"}
                """.formatted(VIN))
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.message").isEqualTo("Client with id 999 does not exist");
    }

    @Test
    void createCar_whenVinIsAlreadyUsed_returns409() {
        long ownerId = createClient();
        createCar(ownerId, VIN);

        post("/api/v1/cars", """
                {"ownerId": %d, "mark": "Honda", "model": "Civic", "year": 2020, "vinCode": "%s"}
                """.formatted(ownerId, VIN))
                .expectStatus().isEqualTo(409)
                .expectHeader().contentTypeCompatibleWith("application/problem+json");
    }

    @Test
    void getCar_whenCarDoesNotExist_returns404() {
        get("/api/v1/cars/999")
                .expectStatus().isNotFound();
    }

    @Test
    void getAllCars_returnsEveryCar() {
        long ownerId = createClient();
        createCar(ownerId, VIN);
        createCar(ownerId, "1HGCM82633A004352");

        get("/api/v1/cars")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2);
    }

    @Test
    void updateCar_returns200_andKeepsVinAndOwner() {
        long ownerId = createClient();
        long id = createCar(ownerId, VIN);

        put("/api/v1/cars", """
                {"id": %d, "mark": "Toyota", "model": " Camry ", "year": 2021}
                """.formatted(id))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.model").isEqualTo("Camry")
                .jsonPath("$.year").isEqualTo(2021)
                .jsonPath("$.vinCode").isEqualTo(VIN)
                .jsonPath("$.owner.id").isEqualTo(ownerId);
    }

    @Test
    void updateCar_whenCarDoesNotExist_returns404() {
        put("/api/v1/cars", """
                {"id": 999, "mark": "Toyota", "model": "Camry", "year": 2021}
                """)
                .expectStatus().isNotFound();
    }

    @Test
    void updateCar_withInvalidYear_returns400() {
        long id = createCar(createClient(), VIN);

        put("/api/v1/cars", """
                {"id": %d, "mark": "Toyota", "model": "Camry", "year": 1500}
                """.formatted(id))
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errors.year").isEqualTo("Year must be 1886 or later");
    }

    @Test
    void deleteCar_returns204_thenGetReturns404() {
        long id = createCar(createClient(), VIN);

        delete("/api/v1/cars/" + id)
                .expectStatus().isNoContent();

        get("/api/v1/cars/" + id)
                .expectStatus().isNotFound();
    }

    @Test
    void deleteCar_whenCarDoesNotExist_returns404() {
        delete("/api/v1/cars/999")
                .expectStatus().isNotFound();
    }
}
