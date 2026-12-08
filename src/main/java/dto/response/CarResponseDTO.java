package dto.response;

import dto.ClientDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CarResponseDTO {

    private Long id;
    private String mark;
    private String model;
    private int year;
    private String vinCode;
    private ClientDTO owner;
}
