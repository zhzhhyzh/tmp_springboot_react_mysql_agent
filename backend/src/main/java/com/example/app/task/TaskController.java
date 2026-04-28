package com.example.app.task;

import com.example.app.common.ApiResponse;
import com.example.app.common.PageResult;
import com.example.app.task.dto.TaskReq;
import com.example.app.task.entity.Task;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    @GetMapping
    public ApiResponse<PageResult<Task>> list(@RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) TaskStatus status,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(taskService.list(keyword, status, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<Task> get(@PathVariable Long id) {
        return ApiResponse.ok(taskService.get(id));
    }

    @PostMapping
    public ApiResponse<Task> create(@Valid @RequestBody TaskReq req) {
        return ApiResponse.ok(taskService.create(req));
    }

    @PutMapping("/{id}")
    public ApiResponse<Task> update(@PathVariable Long id, @Valid @RequestBody TaskReq req) {
        return ApiResponse.ok(taskService.update(id, req));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        taskService.delete(id);
        return ApiResponse.ok(null);
    }
}
