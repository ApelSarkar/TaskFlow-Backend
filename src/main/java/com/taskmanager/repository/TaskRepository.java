package com.taskmanager.repository;

import com.taskmanager.entity.Task;
import com.taskmanager.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    @Query("SELECT t FROM Task t WHERE " +
            "(t.createdBy = :user OR t.assignedTo = :user) " +
            "AND (:status IS NULL OR t.status = :status) " +
            "AND (:priority IS NULL OR t.priority = :priority) " +
            "AND (:keyword IS NULL OR LOWER(t.title) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
            "     OR LOWER(t.description) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<Task> findMyTasksWithFilters(
            @Param("user") User user,
            @Param("status") Task.Status status,
            @Param("priority") Task.Priority priority,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    long countByCreatedByOrAssignedTo(User createdBy, User assignedTo);

    long countByCreatedByAndStatusOrAssignedToAndStatus(
            User createdBy, Task.Status status1,
            User assignedTo, Task.Status status2);

    long countByStatus(Task.Status status);

    List<Task> findTop10ByOrderByUpdatedAtDesc();
}