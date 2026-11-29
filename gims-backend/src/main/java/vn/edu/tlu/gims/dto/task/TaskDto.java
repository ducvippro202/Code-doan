package vn.edu.tlu.gims.dto.task;

import vn.edu.tlu.gims.entity.Task;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class TaskDto {
    private Long id;
    private Long companyId;
    private String companyName;
    private Long batchId;
    private Long positionId;
    private String positionTitle;
    private String title;
    private String description;
    private List<String> requirements;
    private LocalDate deadline;
    private String status;
    private long submittedCount;
    private long totalAssigned;
    private SubmissionDto mySubmission;
    private List<SubmissionDto> submissions;

    public static TaskDto fromEntity(
            Task t,
            long submittedCount,
            long totalAssigned,
            SubmissionDto mySubmission,
            List<SubmissionDto> submissions
    ) {
        TaskDto dto = new TaskDto();
        dto.setId(t.getId());
        dto.setCompanyId(t.getCompany().getId());
        dto.setCompanyName(t.getCompany().getName());
        dto.setBatchId(t.getBatch().getId());
        if (t.getPosition() != null) {
            dto.setPositionId(t.getPosition().getId());
            dto.setPositionTitle(t.getPosition().getTitle());
        }
        dto.setTitle(t.getTitle());
        dto.setDescription(t.getDescription());
        dto.setRequirements(splitLines(t.getRequirementsText()));
        dto.setDeadline(t.getDeadline());
        dto.setStatus(t.getStatus().name());
        dto.setSubmittedCount(submittedCount);
        dto.setTotalAssigned(totalAssigned);
        dto.setMySubmission(mySubmission);
        dto.setSubmissions(submissions != null ? submissions : Collections.emptyList());
        return dto;
    }

    private static List<String> splitLines(String raw) {
        if (raw == null || raw.isBlank()) return Collections.emptyList();
        return Arrays.stream(raw.split("\\r?\\n"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCompanyId() { return companyId; }
    public void setCompanyId(Long companyId) { this.companyId = companyId; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public Long getBatchId() { return batchId; }
    public void setBatchId(Long batchId) { this.batchId = batchId; }

    public Long getPositionId() { return positionId; }
    public void setPositionId(Long positionId) { this.positionId = positionId; }

    public String getPositionTitle() { return positionTitle; }
    public void setPositionTitle(String positionTitle) { this.positionTitle = positionTitle; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public List<String> getRequirements() { return requirements; }
    public void setRequirements(List<String> requirements) { this.requirements = requirements; }

    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getSubmittedCount() { return submittedCount; }
    public void setSubmittedCount(long submittedCount) { this.submittedCount = submittedCount; }

    public long getTotalAssigned() { return totalAssigned; }
    public void setTotalAssigned(long totalAssigned) { this.totalAssigned = totalAssigned; }

    public SubmissionDto getMySubmission() { return mySubmission; }
    public void setMySubmission(SubmissionDto mySubmission) { this.mySubmission = mySubmission; }

    public List<SubmissionDto> getSubmissions() { return submissions; }
    public void setSubmissions(List<SubmissionDto> submissions) { this.submissions = submissions; }
}
