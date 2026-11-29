package vn.edu.tlu.gims.dto.task;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

public class TaskRequest {
    @NotBlank(message = "Tên nhiệm vụ không được để trống")
    private String title;

    private Long positionId;
    private String description;
    private List<String> requirements;

    @NotNull(message = "Hạn nộp không được để trống")
    private LocalDate deadline;

    private String status;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public Long getPositionId() { return positionId; }
    public void setPositionId(Long positionId) { this.positionId = positionId; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public List<String> getRequirements() { return requirements; }
    public void setRequirements(List<String> requirements) { this.requirements = requirements; }

    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
