package com.taskmanager.service;

import com.taskmanager.dto.request.TaskRequest;
import com.taskmanager.dto.response.TaskResponse;
import com.taskmanager.entity.Task;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TaskService {
    TaskResponse createTask(TaskRequest request, String userEmail);
    TaskResponse updateTask(Long taskId, TaskRequest request, String userEmail);
    TaskResponse assignTask(Long taskId, Long assignedToId, String managerEmail);
    TaskResponse updateStatus(Long taskId, Task.Status newStatus, String userEmail);
    void deleteTask(Long taskId, String userEmail);
    TaskResponse getTaskById(Long taskId, String userEmail);
    Page<TaskResponse> getMyTasks(String userEmail, Task.Status status, Task.Priority priority, String keyword, Pageable pageable);
}