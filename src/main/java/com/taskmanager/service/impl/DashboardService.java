package com.taskmanager.service.impl;

import com.taskmanager.dto.response.TaskResponse;
import com.taskmanager.entity.Task;
import com.taskmanager.entity.User;
import com.taskmanager.repository.TaskRepository;
import com.taskmanager.repository.UserRepository;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    public DashboardData getDashboardData(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        long total = taskRepository.countByCreatedByOrAssignedTo(user, user);
        long completed = taskRepository.countByCreatedByAndStatusOrAssignedToAndStatus(
                user, Task.Status.COMPLETED, user, Task.Status.COMPLETED);
        long inProgress = taskRepository.countByCreatedByAndStatusOrAssignedToAndStatus(
                user, Task.Status.IN_PROGRESS, user, Task.Status.IN_PROGRESS);
        long pending = taskRepository.countByCreatedByAndStatusOrAssignedToAndStatus(
                user, Task.Status.NEW, user, Task.Status.NEW);

        Map<String, Long> statusDistribution = new HashMap<>();
        statusDistribution.put("NEW", pending);
        statusDistribution.put("IN_PROGRESS", inProgress);
        statusDistribution.put("COMPLETED", completed);

        List<TaskResponse> recentTasks = taskRepository.findTop10ByOrderByUpdatedAtDesc()
                .stream().map(TaskResponse::from).collect(Collectors.toList());

        return DashboardData.builder()
                .totalTasks(total)
                .completedTasks(completed)
                .ongoingTasks(inProgress)
                .pendingTasks(pending)
                .statusDistribution(statusDistribution)
                .recentTasks(recentTasks)
                .build();
    }

    @Data
    @Builder
    @AllArgsConstructor
    public static class DashboardData {
        private long totalTasks;
        private long completedTasks;
        private long ongoingTasks;
        private long pendingTasks;
        private Map<String, Long> statusDistribution;
        private List<TaskResponse> recentTasks;
    }
}