package vn.edu.tlu.gims.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "evaluations",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_evaluation_student_batch", columnNames = {"student_id", "batch_id"})
    }
)
public class Evaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id", nullable = false)
    private InternshipBatch batch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id")
    private Company company;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lecturer_id")
    private Lecturer lecturer;

    @Column(name = "score_attitude", precision = 4, scale = 2)
    private BigDecimal scoreAttitude;

    @Column(name = "score_technical", precision = 4, scale = 2)
    private BigDecimal scoreTechnical;

    @Column(name = "score_communication", precision = 4, scale = 2)
    private BigDecimal scoreCommunication;

    @Column(name = "score_creativity", precision = 4, scale = 2)
    private BigDecimal scoreCreativity;

    @Column(name = "score_deadline", precision = 4, scale = 2)
    private BigDecimal scoreDeadline;

    @Column(name = "company_score", precision = 4, scale = 2)
    private BigDecimal companyScore;

    @Column(name = "company_comment", columnDefinition = "TEXT")
    private String companyComment;

    @Column(name = "lecturer_score", precision = 4, scale = 2)
    private BigDecimal lecturerScore;

    @Column(name = "lecturer_comment", columnDefinition = "TEXT")
    private String lecturerComment;

    @Column(name = "final_score", precision = 4, scale = 2)
    private BigDecimal finalScore;

    @Column(name = "rank_label", length = 40)
    private String rankLabel;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onSave() {
        updatedAt = LocalDateTime.now();
    }

    public Evaluation() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }

    public InternshipBatch getBatch() { return batch; }
    public void setBatch(InternshipBatch batch) { this.batch = batch; }

    public Company getCompany() { return company; }
    public void setCompany(Company company) { this.company = company; }

    public Lecturer getLecturer() { return lecturer; }
    public void setLecturer(Lecturer lecturer) { this.lecturer = lecturer; }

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
