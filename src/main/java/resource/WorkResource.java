package resource;

import mapper.WorkMapper;
import dto.response.WorkResponseDTO;
import lombok.RequiredArgsConstructor;
import manager.RepairOrderManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import service.WorkService;

import java.util.List;

/** Works are created through an order: POST /api/v1/orders/{orderId}/works. */
@RestController
@RequestMapping("/api/v1/works")
@RequiredArgsConstructor
@Transactional
public class WorkResource {

    private final RepairOrderManager repairOrderManager;
    private final WorkService workService;
    private final WorkMapper workMapper;

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    @Transactional(readOnly = true)
    public WorkResponseDTO findById(@PathVariable Long id) {
        return workMapper.toDto(workService.findById(id));
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    @Transactional(readOnly = true)
    public List<WorkResponseDTO> findAll() {
        return workService.findAll().stream().map(workMapper::toDto).toList();
    }

    @PostMapping("/{id}/done")
    @ResponseStatus(HttpStatus.OK)
    public WorkResponseDTO markWorkDone(@PathVariable Long id) {
        return repairOrderManager.markWorkDone(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteWork(@PathVariable Long id) {
        workService.delete(id);
    }
}
