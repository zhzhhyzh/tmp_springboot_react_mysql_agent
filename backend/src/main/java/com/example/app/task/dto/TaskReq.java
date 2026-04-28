package com.example.app.task.dto;

import com.example.app.task.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class TaskReq {
    @NotBlank @Size(max = 200)
    private String title;

    private String description;

    private TaskStatus status;

    private Long assigneeId;

    private LocalDate dueDate;
}
