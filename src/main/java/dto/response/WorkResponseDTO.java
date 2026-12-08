package dto.response;

import domain.Specialization;

import java.math.BigDecimal;

public record WorkResponseDTO(
        Long id,
        String description,
        BigDecimal workCost,
        BigDecimal autoPartsCost,
        Specialization specialization,
        boolean completed,
        /* Null until the work is added to an order. */
        Long orderId
) {
}
