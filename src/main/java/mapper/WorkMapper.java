package mapper;

import domain.Work;
import dto.request.WorkRequestDTO;
import dto.response.WorkResponseDTO;

public final class WorkMapper {

    private WorkMapper() {
    }

    public static Work toEntity(WorkRequestDTO dto) {
        Work work = new Work();
        work.setDescription(dto.description());
        work.setWorkCost(dto.workCost());
        work.setAutoPartsCost(dto.autoPartsCost());
        work.setSpecialization(dto.specialization());
        return work;
    }

    public static WorkResponseDTO toDto(Work work) {
        return new WorkResponseDTO(
                work.getId(),
                work.getDescription(),
                work.getWorkCost(),
                work.getAutoPartsCost(),
                work.getSpecialization(),
                work.isCompleted(),
                work.getOrder() == null ? null : work.getOrder().getId()
        );
    }
}
