package controller;

import domain.Work;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import service.WorkService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/works")
@RequiredArgsConstructor
public class WorkController {

    private final WorkService workService;

    @PostMapping
    public Work createWork(@RequestBody Work work) {
        return workService.create(work);
    }

    @GetMapping("/{id}")
    public Work findById(@PathVariable Long id) {
        return workService.findById(id);
    }

    @DeleteMapping("/{id}")
    public void deleteWork(@PathVariable Long id) {
        workService.delete(id);
    }

    @GetMapping
    public List<Work> findAll() {
        return workService.findAll();
    }
}
