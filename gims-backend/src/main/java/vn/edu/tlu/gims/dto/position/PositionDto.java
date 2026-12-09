package vn.edu.tlu.gims.dto.position;

import vn.edu.tlu.gims.entity.InternshipPosition;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class PositionDto {
    private Long id;
    private Long companyId;
    private String companyName;
    private String companyShortName;
    private String companyAddress;
    private String companyWebsite;
    private String companyContactEmail;
    private String companyPhone;
    private String companyRepresentative;
    private Long batchId;
    private String batchShortName;
    private Long majorId;
    private String majorName;
    private String title;
    private String fieldName;
    private String location;
    private String duration;
    private String periodText;
    private String mentorName;
    private Integer quota;
    private long registeredCount;
    private long approvedCount;
    private long pendingCount;
    private String status;
    private String rejectionReason;
    private List<String> skills;
    private String description;
    private List<String> responsibilities;
    private List<String> requirements;
    private LocalDate submittedDate;

    public static PositionDto fromEntity(
            InternshipPosition p,
            long registeredCount,
            long approvedCount,
            long pendingCount
    ) {
        PositionDto dto = new PositionDto();
        dto.setId(p.getId());
        dto.setCompanyId(p.getCompany().getId());
        dto.setCompanyName(p.getCompany().getName());
        dto.setCompanyShortName(p.getCompany().getShortName());
        dto.setCompanyAddress(p.getCompany().getAddress());
        dto.setCompanyWebsite(p.getCompany().getWebsite());
        dto.setCompanyContactEmail(p.getCompany().getContactEmail());
        dto.setCompanyPhone(p.getCompany().getUser() != null ? p.getCompany().getUser().getPhone() : null);
        dto.setCompanyRepresentative(p.getCompany().getRepresentative());
        dto.setBatchId(p.getBatch().getId());
        dto.setBatchShortName(p.getBatch().getShortName());
        dto.setMajorId(p.getMajor().getId());
        dto.setMajorName(p.getMajor().getName());
        dto.setTitle(p.getTitle());
        dto.setFieldName(p.getFieldName());
        dto.setLocation(p.getLocation());
        dto.setDuration(p.getDuration());
        dto.setPeriodText(p.getPeriodText());
        dto.setMentorName(p.getMentorName());
        dto.setQuota(p.getQuota());
        dto.setRegisteredCount(registeredCount);
        dto.setApprovedCount(approvedCount);
        dto.setPendingCount(pendingCount);
        dto.setStatus(p.getStatus().name());
        dto.setRejectionReason(p.getRejectionReason());
        dto.setSkills(splitText(p.getSkillsText(), ","));
        dto.setDescription(p.getDescription());
        dto.setResponsibilities(splitText(p.getResponsibilitiesText(), "\\r?\\n"));
        dto.setRequirements(splitText(p.getRequirementsText(), "\\r?\\n"));
        dto.setSubmittedDate(p.getSubmittedDate());
        return dto;
    }

    private static List<String> splitText(String raw, String regex) {
        if (raw == null || raw.isBlank()) return Collections.emptyList();
        return Arrays.stream(raw.split(regex))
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

    public String getCompanyShortName() { return companyShortName; }
    public void setCompanyShortName(String companyShortName) { this.companyShortName = companyShortName; }

    public String getCompanyAddress() { return companyAddress; }
    public void setCompanyAddress(String companyAddress) { this.companyAddress = companyAddress; }

    public String getCompanyWebsite() { return companyWebsite; }
    public void setCompanyWebsite(String companyWebsite) { this.companyWebsite = companyWebsite; }

    public String getCompanyContactEmail() { return companyContactEmail; }
    public void setCompanyContactEmail(String companyContactEmail) { this.companyContactEmail = companyContactEmail; }

    public String getCompanyPhone() { return companyPhone; }
    public void setCompanyPhone(String companyPhone) { this.companyPhone = companyPhone; }

    public String getCompanyRepresentative() { return companyRepresentative; }
    public void setCompanyRepresentative(String companyRepresentative) { this.companyRepresentative = companyRepresentative; }

    public Long getBatchId() { return batchId; }
    public void setBatchId(Long batchId) { this.batchId = batchId; }

    public String getBatchShortName() { return batchShortName; }
    public void setBatchShortName(String batchShortName) { this.batchShortName = batchShortName; }

    public Long getMajorId() { return majorId; }
    public void setMajorId(Long majorId) { this.majorId = majorId; }

    public String getMajorName() { return majorName; }
    public void setMajorName(String majorName) { this.majorName = majorName; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getFieldName() { return fieldName; }
    public void setFieldName(String fieldName) { this.fieldName = fieldName; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }

    public String getPeriodText() { return periodText; }
    public void setPeriodText(String periodText) { this.periodText = periodText; }

    public String getMentorName() { return mentorName; }
    public void setMentorName(String mentorName) { this.mentorName = mentorName; }

    public Integer getQuota() { return quota; }
    public void setQuota(Integer quota) { this.quota = quota; }

    public long getRegisteredCount() { return registeredCount; }
    public void setRegisteredCount(long registeredCount) { this.registeredCount = registeredCount; }

    public long getApprovedCount() { return approvedCount; }
    public void setApprovedCount(long approvedCount) { this.approvedCount = approvedCount; }

    public long getPendingCount() { return pendingCount; }
    public void setPendingCount(long pendingCount) { this.pendingCount = pendingCount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }

    public List<String> getSkills() { return skills; }
    public void setSkills(List<String> skills) { this.skills = skills; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public List<String> getResponsibilities() { return responsibilities; }
    public void setResponsibilities(List<String> responsibilities) { this.responsibilities = responsibilities; }

    public List<String> getRequirements() { return requirements; }
    public void setRequirements(List<String> requirements) { this.requirements = requirements; }

    public LocalDate getSubmittedDate() { return submittedDate; }
    public void setSubmittedDate(LocalDate submittedDate) { this.submittedDate = submittedDate; }
}
