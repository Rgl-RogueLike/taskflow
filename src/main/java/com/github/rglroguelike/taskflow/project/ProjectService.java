package com.github.rglroguelike.taskflow.project;

import com.github.rglroguelike.taskflow.common.ConflictException;
import com.github.rglroguelike.taskflow.common.NotFoundException;
import com.github.rglroguelike.taskflow.security.CurrentUserService;
import com.github.rglroguelike.taskflow.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final CurrentUserService currentUserService;

    public ProjectService(ProjectRepository projectRepository,
                          CurrentUserService currentUserService) {
        this.projectRepository = projectRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public ProjectResponse create(ProjectRequest request) {
        User owner = currentUserService.getCurrentUser();
        String name = request.name().trim();

        if (projectRepository.existsByOwnerIdAndName(owner.getId(), name)) {
            throw new ConflictException("Project with name '" + name + "' already exists");
        }

        Project project = projectRepository.save(new Project(name, owner));
        return ProjectResponse.from(project);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> findAll() {
        User owner = currentUserService.getCurrentUser();
        return projectRepository.findAllByOwnerIdOrderByIdAsc(owner.getId()).stream()
                .map(ProjectResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProjectResponse findById(Long id) {
        User owner = currentUserService.getCurrentUser();
        return projectRepository.findByIdAndOwnerId(id, owner.getId())
                .map(ProjectResponse::from)
                .orElseThrow(() -> new NotFoundException("Project not found: " + id));
    }
}
