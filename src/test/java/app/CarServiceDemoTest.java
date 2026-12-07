package app;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;

import java.util.TimeZone;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mockStatic;

class CarServiceDemoTest {
    @Test
    void main_whenCalled_setsUtcAndStartsSpringApplication() {
        assertNotNull(new CarServiceDemo());
        TimeZone original = TimeZone.getDefault();
        try (MockedStatic<SpringApplication> springApplication = mockStatic(SpringApplication.class)) {
            CarServiceDemo.main(new String[0]);

            org.junit.jupiter.api.Assertions.assertEquals("UTC", TimeZone.getDefault().getID());
            springApplication.verify(() -> SpringApplication.run(CarServiceDemo.class, new String[0]));
        } finally {
            TimeZone.setDefault(original);
        }
    }
}
