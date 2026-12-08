package dto.response;

public record CarResponseDTO(
        Long id,
        String mark,
        String model,
        int year,
        String vinCode,
        ClientResponseDTO owner
) {
}
