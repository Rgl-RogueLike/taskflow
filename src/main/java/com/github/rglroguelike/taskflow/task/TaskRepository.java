package com.github.rglroguelike.taskflow.task;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findAllByProjectId(Long projectId);

    List<Task> findAllByProjectIdAndStatus(Long projectId, TaskStatus status);

    long countByProjectIdAndStatus(Long projectId, TaskStatus status);
}
