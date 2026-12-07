package domain.work;

import domain.Order;
import domain.Specialization;
import domain.Work;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class WorkTest {
    @Test
    void noArgsConstructor_whenWorkCreated_initializesDefaultFields() {
        Work work = new Work();

        assertNull(work.getId());
        assertNull(work.getDescription());
        assertFalse(work.isCompleted());
        assertNull(work.getWorkCost());
        assertNull(work.getAutoPartsCost());
        assertNull(work.getSpecialization());
        assertNull(work.getOrder());
    }

    @Test
    void accessors_whenWorkUsed_coverEveryField() {
        Work work = new Work();
        Order order = new Order();
        BigDecimal workCost = new BigDecimal("45.00");
        BigDecimal partsCost = new BigDecimal("12.50");

        work.setId(10L);
        work.setDescription("Replace filter");
        work.setCompleted(true);
        work.setWorkCost(workCost);
        work.setAutoPartsCost(partsCost);
        work.setSpecialization(Specialization.GENERAL_SERVICE);
        work.setOrder(order);

        assertEquals(10L, work.getId());
        assertEquals("Replace filter", work.getDescription());
        assertTrue(work.isCompleted());
        assertSame(workCost, work.getWorkCost());
        assertSame(partsCost, work.getAutoPartsCost());
        assertEquals(Specialization.GENERAL_SERVICE, work.getSpecialization());
        assertSame(order, work.getOrder());
    }
}
