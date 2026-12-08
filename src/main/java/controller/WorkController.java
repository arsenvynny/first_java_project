package controller;

import mapper.WorkMapper;
import dto.response.WorkResponseDTO;
import lombok.RequiredArgsConstructor;
import manager.RepairOrderManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import service.WorkService;

import java.util.List;

/** Works are created through an order: POST /api/v1/orders/{orderId}/works. */
@RestController
@RequestMapping("/api/v1/works")
@RequiredArgsConstructor
@Transactional
public class WorkController {

    private final RepairOrderManager repairOrderManager;
    private final WorkService workService;

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public WorkResponseDTO findById(@PathVariable Long id) {
        return WorkMapper.toDto(workService.findById(id));
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<WorkResponseDTO> findAll() {
        return workService.findAll().stream().map(WorkMapper::toDto).toList();
    }

    @PostMapping("/{id}/done")
    public WorkResponseDTO markWorkDone(@PathVariable Long id) {
        repairOrderManager.markWorkDone(id);
        return WorkMapper.toDto(workService.findById(id));
    }

    @DeleteMapping("/{id}")
    public void deleteWork(@PathVariable Long id) {
        workService.delete(id);
    }
}
