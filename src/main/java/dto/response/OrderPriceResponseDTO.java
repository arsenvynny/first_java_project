package dto.response;

import java.math.BigDecimal;

/** The price the client pays: works and parts with the pricing policy applied. */
public record OrderPriceResponseDTO(
        Long orderId,
        BigDecimal price
) {
}
