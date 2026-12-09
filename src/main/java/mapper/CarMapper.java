package mapper;

import domain.Car;
import dto.request.CarRequestDTO;
import dto.response.CarResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CarMapper {

    private final ClientMapper clientMapper;

    /** The owner is not set here: RepairOrderManager loads it by ownerId. */
    public Car toEntity(CarRequestDTO dto) {
        Car car = new Car();
        car.setMark(dto.mark());
        car.setModel(dto.model());
        car.setYear(dto.year());
        car.setVinCode(dto.vinCode());
        return car;
    }

    public CarResponseDTO toDto(Car car) {
        if (car == null) {
            return null;
        }
        return new CarResponseDTO(
                car.getId(),
                car.getMark(),
                car.getModel(),
                car.getYear(),
                car.getVinCode(),
                clientMapper.toDto(car.getOwner())
        );
    }
}
