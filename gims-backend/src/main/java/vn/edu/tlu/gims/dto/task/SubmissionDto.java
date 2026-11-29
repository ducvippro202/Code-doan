package vn.edu.tlu.gims.dto.task;

import vn.edu.tlu.gims.entity.Submission;

import java.time.LocalDateTime;

public class SubmissionDto {
    private Long id;
    private Long taskId;
    private String taskTitle;
    private Long studentId;
    private String studentName;
    private String studentCode;
    private String fileName;
    private String studentNote;
    private String companyFeedback;
    private String status;
    private LocalDateTime submittedAt;

    public static SubmissionDto fromEntity(Submission s) {
        SubmissionDto dto = new SubmissionDto();
        dto.setId(s.getId());
        dto.setTaskId(s.getTask().getId());
        dto.setTaskTitle(s.getTask().getTitle());
        dto.setStudentId(s.getStudent().getId());
        dto.setStudentName(s.getStudent().getUser().getFullName());
        dto.setStudentCode(s.getStudent().getStudentCode());
        dto.setFileName(s.getFileName());
        dto.setStudentNote(s.getStudentNote());
        dto.setCompanyFeedback(s.getCompanyFeedback());
        dto.setStatus(s.getStatus().name());
        dto.setSubmittedAt(s.getSubmittedAt());
        return dto;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }

    public String getTaskTitle() { return taskTitle; }
    public void setTaskTitle(String taskTitle) { this.taskTitle = taskTitle; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }

    public String getStudentCode() { return studentCode; }
    public void setStudentCode(String studentCode) { this.studentCode = studentCode; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getStudentNote() { return studentNote; }
    public void setStudentNote(String studentNote) { this.studentNote = studentNote; }

    public String getCompanyFeedback() { return companyFeedback; }
    public void setCompanyFeedback(String companyFeedback) { this.companyFeedback = companyFeedback; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
}
