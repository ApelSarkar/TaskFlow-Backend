package com.taskmanager.controller;

import com.taskmanager.dto.request.TaskRequest;
import com.taskmanager.dto.response.ApiResponse;
import com.taskmanager.dto.response.TaskResponse;
import com.taskmanager.entity.Task;
import com.taskmanager.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    /**
     * POST /api/tasks
     * Create a new task (any authenticated user)
     */
    @PostMapping
    public ResponseEntity<ApiResponse<TaskResponse>> createTask(
            @Valid @RequestBody TaskRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        TaskResponse task = taskService.createTask(request, userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Task created", task));
    }

    /**
     * GET /api/tasks/my
     * Get my assigned tasks with filters + pagination
     * Query params: status, priority, keyword, page, size, sort
     */
    @GetMapping("/my")
    public ResponseEntity<ApiResponse<Page<TaskResponse>>> getMyTasks(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "updatedAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        Task.Status taskStatus = status != null ? Task.Status.valueOf(status.toUpperCase()) : null;
        Task.Priority taskPriority = priority != null ? Task.Priority.valueOf(priority.toUpperCase()) : null;

        Sort sort = sortDir.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        PageRequest pageable = PageRequest.of(page, size, sort);

        Page<TaskResponse> tasks = taskService.getMyTasks(
                userDetails.getUsername(), taskStatus, taskPriority, keyword, pageable);
        return ResponseEntity.ok(ApiResponse.success(tasks));
    }

    /**
     * GET /api/tasks/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TaskResponse>> getTask(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success(
                taskService.getTaskById(id, userDetails.getUsername())));
    }

    /**
     * PUT /api/tasks/{id}
     * Update task details
     */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<TaskResponse>> updateTask(
            @PathVariable Long id,
            @Valid @RequestBody TaskRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success("Task updated",
                taskService.updateTask(id, request, userDetails.getUsername())));
    }

    /**
     * PATCH /api/tasks/{id}/assign
     * Assign task to a user (MANAGER role only)
     * Body: { "assignedToId": 5 }
     */
    @PatchMapping("/{id}/assign")
    public ResponseEntity<ApiResponse<TaskResponse>> assignTask(
            @PathVariable Long id,
            @RequestBody Map<String, Long> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long assignedToId = body.get("assignedToId");
        return ResponseEntity.ok(ApiResponse.success("Task assigned",
                taskService.assignTask(id, assignedToId, userDetails.getUsername())));
    }

    /**
     * PATCH /api/tasks/{id}/status
     * Update status: NEW → IN_PROGRESS → COMPLETED
     * Body: { "status": "IN_PROGRESS" }
     */
    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<TaskResponse>> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        Task.Status newStatus = Task.Status.valueOf(body.get("status").toUpperCase());
        return ResponseEntity.ok(ApiResponse.success("Status updated",
                taskService.updateStatus(id, newStatus, userDetails.getUsername())));
    }

    /**
     * DELETE /api/tasks/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteTask(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        taskService.deleteTask(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Task deleted", null));
    }
}