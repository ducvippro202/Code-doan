package vn.edu.tlu.gims.dto.evaluation;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class EvaluationDto {
    private Long id;
    private Long studentId;
    private String studentName;
    private String studentCode;
    private String avatarLetter;
    private String majorName;
    private String positionTitle;
    private Long companyId;
    private String companyName;
    private String companyShortName;
    private String approvalStatus;
    private BigDecimal scoreAttitude;
    private BigDecimal scoreTechnical;
    private BigDecimal scoreCommunication;
    private BigDecimal scoreCreativity;
    private BigDecimal scoreDeadline;
    private BigDecimal companyScore;
    private String companyComment;
    private BigDecimal lecturerScore;
    private String lecturerComment;
    private BigDecimal finalScore;
    private String rankLabel;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }

    public String getStudentCode() { return studentCode; }
    public void setStudentCode(String studentCode) { this.studentCode = studentCode; }

    public String getAvatarLetter() { return avatarLetter; }
    public void setAvatarLetter(String avatarLetter) { this.avatarLetter = avatarLetter; }

    public String getMajorName() { return majorName; }
    public void setMajorName(String majorName) { this.majorName = majorName; }

    public String getPositionTitle() { return positionTitle; }
    public void setPositionTitle(String positionTitle) { this.positionTitle = positionTitle; }

    public Long getCompanyId() { return companyId; }
    public void setCompanyId(Long companyId) { this.companyId = companyId; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getCompanyShortName() { return companyShortName; }
    public void setCompanyShortName(String companyShortName) { this.companyShortName = companyShortName; }

    public String getApprovalStatus() { return approvalStatus; }
    public void setApprovalStatus(String approvalStatus) { this.approvalStatus = approvalStatus; }

    public BigDecimal getScoreAttitude() { return scoreAttitude; }
    public void setScoreAttitude(BigDecimal scoreAttitude) { this.scoreAttitude = scoreAttitude; }

    public BigDecimal getScoreTechnical() { return scoreTechnical; }
    public void setScoreTechnical(BigDecimal scoreTechnical) { this.scoreTechnical = scoreTechnical; }

    public BigDecimal getScoreCommunication() { return scoreCommunication; }
    public void setScoreCommunication(BigDecimal scoreCommunication) { this.scoreCommunication = scoreCommunication; }

    public BigDecimal getScoreCreativity() { return scoreCreativity; }
    public void setScoreCreativity(BigDecimal scoreCreativity) { this.scoreCreativity = scoreCreativity; }

    public BigDecimal getScoreDeadline() { return scoreDeadline; }
    public void setScoreDeadline(BigDecimal scoreDeadline) { this.scoreDeadline = scoreDeadline; }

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

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
