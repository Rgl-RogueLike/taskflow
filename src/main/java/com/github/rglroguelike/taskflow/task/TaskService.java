package com.github.rglroguelike.taskflow.task;

import com.github.rglroguelike.taskflow.common.BadRequestException;
import com.github.rglroguelike.taskflow.common.NotFoundException;
import com.github.rglroguelike.taskflow.project.Project;
import com.github.rglroguelike.taskflow.project.ProjectRepository;
import com.github.rglroguelike.taskflow.security.CurrentUserService;
import com.github.rglroguelike.taskflow.user.User;
import com.github.rglroguelike.taskflow.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;

    public TaskService(TaskRepository taskRepository,
                       ProjectRepository projectRepository,
                       UserRepository userRepository,
                       CurrentUserService currentUserService) {
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public TaskResponse create(Long projectId, TaskRequest request) {
        Project project = ownProject(projectId);
        Task task = new Task(project, request.title().trim(), request.priority());
        task.setDescription(request.description());
        return TaskResponse.from(taskRepository.save(task));
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> findByProject(Long projectId) {
        ownProject(projectId);
        return taskRepository.findAllByProjectIdOrderByIdAsc(projectId).stream()
                .map(TaskResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public TaskResponse findById(Long taskId) {
        return TaskResponse.from(ownTask(taskId));
    }

    @Transactional
    public TaskResponse update(Long taskId, TaskUpdateRequest request) {
        Task task = ownTask(taskId);

        if (request.title() != null) {
            task.setTitle(request.title().trim());
        }
        if (request.description() != null) {
            task.setDescription(request.description());
        }
        if (request.status() != null) {
            task.setStatus(request.status());
        }
        if (request.priority() != null) {
            task.setPriority(request.priority());
        }
        if (request.assigneeEmail() != null) {
            task.setAssignee(resolveAssignee(request.assigneeEmail()));
        }

        return TaskResponse.from(taskRepository.saveAndFlush(task));
    }

    @Transactional
    public void delete(Long taskId) {
        taskRepository.delete(ownTask(taskId));
    }

    private Project ownProject(Long projectId) {
        User owner = currentUserService.getCurrentUser();
        return projectRepository.findByIdAndOwnerId(projectId, owner.getId())
                .orElseThrow(() -> new NotFoundException("Project not found: " + projectId));
    }

    private Task ownTask(Long taskId) {
        User owner = currentUserService.getCurrentUser();
        return taskRepository.findByIdAndProjectOwnerId(taskId, owner.getId())
                .orElseThrow(() -> new NotFoundException("Task not found: " + taskId));
    }

    private User resolveAssignee(String email) {
        if (email.isBlank()) {
            return null;
        }
        return userRepository.findByEmail(email.trim())
                .orElseThrow(() -> new BadRequestException("Unknown assignee: " + email));
    }
}
