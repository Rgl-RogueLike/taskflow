package com.github.rglroguelike.taskflow.task;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TaskUpdateRequest(
        @Pattern(regexp = ".*\\S.*", message = "title must not be blank")
        @Size(max = 120, message = "title must not exceed 120 characters")
        String title,

        @Size(max = 2000, message = "description must not exceed 2000 characters")
        String description,

        TaskStatus status,

        TaskPriority priority,

        @Email(message = "assigneeEmail must be valid")
        String assigneeEmail
) {
}
