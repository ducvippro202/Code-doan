package vn.edu.tlu.gims.dto.position;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public class PositionRequest {
    @NotBlank(message = "Tên vị trí tuyển dụng không được để trống")
    private String title;

    @NotNull(message = "Chuyên ngành không được để trống")
    private Long majorId;

    private String fieldName;
    private String location;
    private String duration;
    private String mentorName;

    @NotNull(message = "Chỉ tiêu không được để trống")
    @Min(value = 1, message = "Chỉ tiêu phải lớn hơn hoặc bằng 1")
    private Integer quota;

    private List<String> skills;
    private String description;
    private List<String> responsibilities;
    private List<String> requirements;
    private boolean submitForApproval = false;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public Long getMajorId() { return majorId; }
    public void setMajorId(Long majorId) { this.majorId = majorId; }

    public String getFieldName() { return fieldName; }
    public void setFieldName(String fieldName) { this.fieldName = fieldName; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }

    public String getMentorName() { return mentorName; }
    public void setMentorName(String mentorName) { this.mentorName = mentorName; }

    public Integer getQuota() { return quota; }
    public void setQuota(Integer quota) { this.quota = quota; }

    public List<String> getSkills() { return skills; }
    public void setSkills(List<String> skills) { this.skills = skills; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public List<String> getResponsibilities() { return responsibilities; }
    public void setResponsibilities(List<String> responsibilities) { this.responsibilities = responsibilities; }

    public List<String> getRequirements() { return requirements; }
    public void setRequirements(List<String> requirements) { this.requirements = requirements; }

    public boolean isSubmitForApproval() { return submitForApproval; }
    public void setSubmitForApproval(boolean submitForApproval) { this.submitForApproval = submitForApproval; }
}
