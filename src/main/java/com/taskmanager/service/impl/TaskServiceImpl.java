package com.taskmanager.service.impl;

import com.taskmanager.dto.request.TaskRequest;
import com.taskmanager.dto.response.TaskResponse;
import com.taskmanager.entity.Task;
import com.taskmanager.entity.User;
import com.taskmanager.exception.BadRequestException;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.repository.TaskRepository;
import com.taskmanager.repository.UserRepository;
import com.taskmanager.service.TaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    @Override
    public TaskResponse createTask(TaskRequest request, String userEmail) {
        User creator = getUserByEmail(userEmail);

        if (request.getDueDate().isBefore(request.getStartDate())) {
            throw new BadRequestException("Due date cannot be before start date");
        }

        Task task = Task.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .startDate(request.getStartDate())
                .dueDate(request.getDueDate())
                .priority(request.getPriority())
                .status(Task.Status.NEW)
                .createdBy(creator)
                .build();

        if (request.getAssignedToId() != null) {
            if (creator.getRole() != User.Role.MANAGER && creator.getRole() != User.Role.ADMIN) {
                throw new BadRequestException("Only managers can assign tasks");
            }
            User assignee = getUserById(request.getAssignedToId());
            task.setAssignedTo(assignee);
        }

        return TaskResponse.from(taskRepository.save(task));
    }

    @Override
    public TaskResponse updateTask(Long taskId, TaskRequest request, String userEmail) {
        Task task = getTaskOrThrow(taskId);
        User user = getUserByEmail(userEmail);

        if (task.getStatus() == Task.Status.COMPLETED) {
            throw new BadRequestException("Completed tasks cannot be modified");
        }

        if (!task.getCreatedBy().getId().equals(user.getId()) &&
                user.getRole() != User.Role.MANAGER && user.getRole() != User.Role.ADMIN) {
            throw new BadRequestException("You are not authorized to update this task");
        }

        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setStartDate(request.getStartDate());
        task.setDueDate(request.getDueDate());
        task.setPriority(request.getPriority());

        return TaskResponse.from(taskRepository.save(task));
    }

    @Override
    public TaskResponse assignTask(Long taskId, Long assignedToId, String managerEmail) {
        User manager = getUserByEmail(managerEmail);

        if (manager.getRole() != User.Role.MANAGER && manager.getRole() != User.Role.ADMIN) {
            throw new BadRequestException("Only managers can assign tasks");
        }

        Task task = getTaskOrThrow(taskId);
        User assignee = getUserById(assignedToId);
        task.setAssignedTo(assignee);

        return TaskResponse.from(taskRepository.save(task));
    }

    @Override
    public TaskResponse updateStatus(Long taskId, Task.Status newStatus, String userEmail) {
        Task task = getTaskOrThrow(taskId);
        User user = getUserByEmail(userEmail);

        boolean isAssignee = task.getAssignedTo() != null && task.getAssignedTo().getId().equals(user.getId());
        boolean isCreator = task.getCreatedBy().getId().equals(user.getId());
        boolean isManager = user.getRole() == User.Role.MANAGER || user.getRole() == User.Role.ADMIN;

        if (!isAssignee && !isCreator && !isManager) {
            throw new BadRequestException("You are not authorized to update this task's status");
        }

        validateStatusTransition(task.getStatus(), newStatus);
        task.setStatus(newStatus);

        return TaskResponse.from(taskRepository.save(task));
    }

    @Override
    public void deleteTask(Long taskId, String userEmail) {
        Task task = getTaskOrThrow(taskId);
        User user = getUserByEmail(userEmail);

        if (!task.getCreatedBy().getId().equals(user.getId()) &&
                user.getRole() != User.Role.ADMIN) {
            throw new BadRequestException("You are not authorized to delete this task");
        }
        taskRepository.delete(task);
    }

    @Override
    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Long taskId, String userEmail) {
        return TaskResponse.from(getTaskOrThrow(taskId));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TaskResponse> getMyTasks(String userEmail, Task.Status status, Task.Priority priority,
                                         String keyword, Pageable pageable) {
        User user = getUserByEmail(userEmail);
        return taskRepository
                .findMyTasksWithFilters(user, status, priority, keyword, pageable)  // ← changed
                .map(TaskResponse::from);
    }

    // ─────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────
    private Task getTaskOrThrow(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task", id));
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
    }

    private User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    private void validateStatusTransition(Task.Status current, Task.Status next) {
        boolean valid = switch (current) {
            case NEW -> next == Task.Status.IN_PROGRESS;
            case IN_PROGRESS -> next == Task.Status.COMPLETED;
            case COMPLETED -> false; // Terminal state
        };
        if (!valid) {
            throw new BadRequestException(
                    "Invalid status transition: " + current + " → " + next +
                            ". Allowed: NEW→IN_PROGRESS→COMPLETED");
        }
    }
}