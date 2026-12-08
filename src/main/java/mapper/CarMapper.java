package mapper;

import domain.Car;
import dto.request.CarRequestDTO;
import dto.response.CarResponseDTO;

public final class CarMapper {

    private CarMapper() {
    }

    /** The owner is not set here: RepairOrderManager loads it by ownerId. */
    public static Car toEntity(CarRequestDTO dto) {
        Car car = new Car();
        car.setMark(dto.mark());
        car.setModel(dto.model());
        car.setYear(dto.year());
        car.setVinCode(dto.vinCode());
        return car;
    }

    public static CarResponseDTO toDto(Car car) {
        if (car == null) {
            return null;
        }
        return new CarResponseDTO(
                car.getId(),
                car.getMark(),
                car.getModel(),
                car.getYear(),
                car.getVinCode(),
                ClientMapper.toDto(car.getOwner())
        );
    }
}
