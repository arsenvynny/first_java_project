package dto.response;

import domain.Specialization;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WorkResponseDTO {

    private Long id;
    private String description;
    private BigDecimal workCost;
    private BigDecimal autoPartsCost;
    private Specialization specialization;
    private boolean completed;
    /** Null until the work is added to an order. */
    private Long orderId;
}
