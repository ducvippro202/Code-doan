package vn.edu.tlu.gims.dto.application;

import vn.edu.tlu.gims.entity.Application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class ApplicationDto {
    private Long id;
    private Long studentId;
    private String studentName;
    private String studentCode;
    private String studentMajor;
    private BigDecimal studentGpa;
    private Long positionId;
    private String positionTitle;
    private String companyName;
    private String companyShortName;
    private String location;
    private String periodText;
    private Long batchId;
    private String batchShortName;
    private LocalDate batchRegEnd;
    private String status;
    private LocalDate registeredDate;
    private LocalDateTime reviewedAt;
    private String note;

    public static ApplicationDto fromEntity(Application a) {
        ApplicationDto dto = new ApplicationDto();
        dto.setId(a.getId());
        dto.setStudentId(a.getStudent().getId());
        dto.setStudentName(a.getStudent().getUser().getFullName());
        dto.setStudentCode(a.getStudent().getStudentCode());
        dto.setStudentMajor(a.getStudent().getMajor().getName());
        dto.setStudentGpa(a.getStudent().getGpa());
        dto.setPositionId(a.getPosition().getId());
        dto.setPositionTitle(a.getPosition().getTitle());
        dto.setCompanyName(a.getPosition().getCompany().getName());
        dto.setCompanyShortName(a.getPosition().getCompany().getShortName());
        dto.setLocation(a.getPosition().getLocation());
        dto.setPeriodText(a.getPosition().getPeriodText());
        dto.setBatchId(a.getBatch().getId());
        dto.setBatchShortName(a.getBatch().getShortName());
        dto.setBatchRegEnd(a.getBatch().getRegEnd());
        dto.setStatus(a.getStatus().name());
        dto.setRegisteredDate(a.getRegisteredDate());
        dto.setReviewedAt(a.getReviewedAt());
        dto.setNote(a.getNote());
        return dto;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }

    public String getStudentCode() { return studentCode; }
    public void setStudentCode(String studentCode) { this.studentCode = studentCode; }

    public String getStudentMajor() { return studentMajor; }
    public void setStudentMajor(String studentMajor) { this.studentMajor = studentMajor; }

    public BigDecimal getStudentGpa() { return studentGpa; }
    public void setStudentGpa(BigDecimal studentGpa) { this.studentGpa = studentGpa; }

    public Long getPositionId() { return positionId; }
    public void setPositionId(Long positionId) { this.positionId = positionId; }

    public String getPositionTitle() { return positionTitle; }
    public void setPositionTitle(String positionTitle) { this.positionTitle = positionTitle; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getCompanyShortName() { return companyShortName; }
    public void setCompanyShortName(String companyShortName) { this.companyShortName = companyShortName; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getPeriodText() { return periodText; }
    public void setPeriodText(String periodText) { this.periodText = periodText; }

    public Long getBatchId() { return batchId; }
    public void setBatchId(Long batchId) { this.batchId = batchId; }

    public String getBatchShortName() { return batchShortName; }
    public void setBatchShortName(String batchShortName) { this.batchShortName = batchShortName; }

    public LocalDate getBatchRegEnd() { return batchRegEnd; }
    public void setBatchRegEnd(LocalDate batchRegEnd) { this.batchRegEnd = batchRegEnd; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDate getRegisteredDate() { return registeredDate; }
    public void setRegisteredDate(LocalDate registeredDate) { this.registeredDate = registeredDate; }

    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime reviewedAt) { this.reviewedAt = reviewedAt; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
