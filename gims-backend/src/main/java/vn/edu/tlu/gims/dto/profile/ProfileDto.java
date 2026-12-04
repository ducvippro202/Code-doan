package vn.edu.tlu.gims.dto.profile;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ProfileDto {

    // Thông tin tài khoản chung (users)
    private Long userId;
    private String username;
    private String fullName;
    private String email;
    private String phone;
    private String role;
    private boolean active;
    private LocalDateTime createdAt;

    // Thông tin Sinh viên (SINHVIEN)
    private Long studentId;
    private String studentCode;
    private Long majorId;
    private String majorName;
    private String className;
    private BigDecimal gpa;
    private String internStatus;
    private String avatarLetter;
    private String skillsText;
    private String bio;

    // Tóm tắt thực tập đợt hiện tại của Sinh viên
    private String currentBatchName;
    private String currentBatchShortName;
    private String currentPositionTitle;
    private String currentCompanyName;
    private String currentApplicationStatus;
    private String assignedLecturerName;

    // Thông tin Doanh nghiệp (DOANHNGHIEP)
    private Long companyId;
    private String companyName;
    private String companyShortName;
    private String representative;
    private String contactEmail;
    private String address;
    private String website;
    private Boolean companyApproved;
    private Long activePositionsCount;
    private Long currentInternsCount;

    // Thông tin Giảng viên / Khoa (GIANGVIEN)
    private Long lecturerId;
    private String lecturerCode;
    private String degree;
    private String department;
    private Long pendingPositionsCount;
    private Long totalStudentsCount;

    public ProfileDto() {}

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public String getStudentCode() { return studentCode; }
    public void setStudentCode(String studentCode) { this.studentCode = studentCode; }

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

    public String getAvatarLetter() { return avatarLetter; }
    public void setAvatarLetter(String avatarLetter) { this.avatarLetter = avatarLetter; }

    public String getSkillsText() { return skillsText; }
    public void setSkillsText(String skillsText) { this.skillsText = skillsText; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public String getCurrentBatchName() { return currentBatchName; }
    public void setCurrentBatchName(String currentBatchName) { this.currentBatchName = currentBatchName; }

    public String getCurrentBatchShortName() { return currentBatchShortName; }
    public void setCurrentBatchShortName(String currentBatchShortName) { this.currentBatchShortName = currentBatchShortName; }

    public String getCurrentPositionTitle() { return currentPositionTitle; }
    public void setCurrentPositionTitle(String currentPositionTitle) { this.currentPositionTitle = currentPositionTitle; }

    public String getCurrentCompanyName() { return currentCompanyName; }
    public void setCurrentCompanyName(String currentCompanyName) { this.currentCompanyName = currentCompanyName; }

    public String getCurrentApplicationStatus() { return currentApplicationStatus; }
    public void setCurrentApplicationStatus(String currentApplicationStatus) { this.currentApplicationStatus = currentApplicationStatus; }

    public String getAssignedLecturerName() { return assignedLecturerName; }
    public void setAssignedLecturerName(String assignedLecturerName) { this.assignedLecturerName = assignedLecturerName; }

    public Long getCompanyId() { return companyId; }
    public void setCompanyId(Long companyId) { this.companyId = companyId; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getCompanyShortName() { return companyShortName; }
    public void setCompanyShortName(String companyShortName) { this.companyShortName = companyShortName; }

    public String getRepresentative() { return representative; }
    public void setRepresentative(String representative) { this.representative = representative; }

    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getWebsite() { return website; }
    public void setWebsite(String website) { this.website = website; }

    public Boolean getCompanyApproved() { return companyApproved; }
    public void setCompanyApproved(Boolean companyApproved) { this.companyApproved = companyApproved; }

    public Long getActivePositionsCount() { return activePositionsCount; }
    public void setActivePositionsCount(Long activePositionsCount) { this.activePositionsCount = activePositionsCount; }

    public Long getCurrentInternsCount() { return currentInternsCount; }
    public void setCurrentInternsCount(Long currentInternsCount) { this.currentInternsCount = currentInternsCount; }

    public Long getLecturerId() { return lecturerId; }
    public void setLecturerId(Long lecturerId) { this.lecturerId = lecturerId; }

    public String getLecturerCode() { return lecturerCode; }
    public void setLecturerCode(String lecturerCode) { this.lecturerCode = lecturerCode; }

    public String getDegree() { return degree; }
    public void setDegree(String degree) { this.degree = degree; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public Long getPendingPositionsCount() { return pendingPositionsCount; }
    public void setPendingPositionsCount(Long pendingPositionsCount) { this.pendingPositionsCount = pendingPositionsCount; }

    public Long getTotalStudentsCount() { return totalStudentsCount; }
    public void setTotalStudentsCount(Long totalStudentsCount) { this.totalStudentsCount = totalStudentsCount; }
}
