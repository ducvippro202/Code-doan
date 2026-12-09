package vn.edu.tlu.gims.dto.student;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

public class StudentSummaryDto {
    private Long id;
    private String name;
    private String avatarLetter;
    private String studentCode;
    private String email;
    private String phone;
    private List<String> skills = Collections.emptyList();
    private String bio;
    private Long majorId;
    private String majorName;
    private String className;
    private BigDecimal gpa;
    private String internStatus;
    private Long applicationId;
    private Long lecturerId;
    private String lecturerName;
    private Long positionId;
    private String positionTitle;
    private String companyName;
    private String companyShortName;
    private String approvalStatus;
    private long submittedTasks;
    private long totalTasks;
    private int progressPercent;
    private BigDecimal companyScore;
    private String companyComment;
    private BigDecimal lecturerScore;
    private String lecturerComment;
    private BigDecimal finalScore;
    private String rankLabel;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getAvatarLetter() { return avatarLetter; }
    public void setAvatarLetter(String avatarLetter) { this.avatarLetter = avatarLetter; }

    public String getStudentCode() { return studentCode; }
    public void setStudentCode(String studentCode) { this.studentCode = studentCode; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public List<String> getSkills() { return skills; }
    public void setSkills(List<String> skills) { this.skills = skills; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public Long getMajorId() { return majorId; }
    public void setMajorId(Long majorId) { this.majorId = majorId; }

    public String getMajorName() { return majorName; }
    public void setMajorName(String majorName) { this.majorName = majorName; }

    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }

    public BigDecimal getGpa() { return gpa; }
    public void setGpa(BigDecimal gpa) { this.gpa = gpa; }

    public String getInternStatus() { return internStatus; }
    public void setInternStatus(String internStatus) { this.internStatus = internStatus; }

    public Long getApplicationId() { return applicationId; }
    public void setApplicationId(Long applicationId) { this.applicationId = applicationId; }

    public Long getLecturerId() { return lecturerId; }
    public void setLecturerId(Long lecturerId) { this.lecturerId = lecturerId; }

    public String getLecturerName() { return lecturerName; }
    public void setLecturerName(String lecturerName) { this.lecturerName = lecturerName; }

    public Long getPositionId() { return positionId; }
    public void setPositionId(Long positionId) { this.positionId = positionId; }

    public String getPositionTitle() { return positionTitle; }
    public void setPositionTitle(String positionTitle) { this.positionTitle = positionTitle; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getCompanyShortName() { return companyShortName; }
    public void setCompanyShortName(String companyShortName) { this.companyShortName = companyShortName; }

    public String getApprovalStatus() { return approvalStatus; }
    public void setApprovalStatus(String approvalStatus) { this.approvalStatus = approvalStatus; }

    public long getSubmittedTasks() { return submittedTasks; }
    public void setSubmittedTasks(long submittedTasks) { this.submittedTasks = submittedTasks; }

    public long getTotalTasks() { return totalTasks; }
    public void setTotalTasks(long totalTasks) { this.totalTasks = totalTasks; }

    public int getProgressPercent() { return progressPercent; }
    public void setProgressPercent(int progressPercent) { this.progressPercent = progressPercent; }

    public BigDecimal getCompanyScore() { return companyScore; }
    public void setCompanyScore(BigDecimal companyScore) { this.companyScore = companyScore; }

    public String getCompanyComment() { return companyComment; }
    public void setCompanyComment(String companyComment) { this.companyComment = companyComment; }

    public BigDecimal getLecturerScore() { return lecturerScore; }
    public void setLecturerScore(BigDecimal lecturerScore) { this.lecturerScore = lecturerScore; }

    public String getLecturerComment() { return lecturerComment; }
    public void setLecturerComment(String lecturerComment) { this.lecturerComment = lecturerComment; }

    public BigDecimal getFinalScore() { return finalScore; }
    public void setFinalScore(BigDecimal finalScore) { this.finalScore = finalScore; }

    public String getRankLabel() { return rankLabel; }
    public void setRankLabel(String rankLabel) { this.rankLabel = rankLabel; }
}
