package vn.edu.tlu.gims.entity;

import jakarta.persistence.*;
import vn.edu.tlu.gims.entity.enums.BatchStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "internship_batches")
public class InternshipBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "short_name", nullable = false, length = 80)
    private String shortName;

    @Column(name = "reg_start", nullable = false)
    private LocalDate regStart;

    @Column(name = "reg_end", nullable = false)
    private LocalDate regEnd;

    @Column(name = "intern_start", nullable = false)
    private LocalDate internStart;

    @Column(name = "intern_end", nullable = false)
    private LocalDate internEnd;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BatchStatus status = BatchStatus.OPEN;

    @Column(columnDefinition = "TEXT")
    private String note;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public InternshipBatch() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getShortName() { return shortName; }
    public void setShortName(String shortName) { this.shortName = shortName; }

    public LocalDate getRegStart() { return regStart; }
    public void setRegStart(LocalDate regStart) { this.regStart = regStart; }

    public LocalDate getRegEnd() { return regEnd; }
    public void setRegEnd(LocalDate regEnd) { this.regEnd = regEnd; }

    public LocalDate getInternStart() { return internStart; }
    public void setInternStart(LocalDate internStart) { this.internStart = internStart; }

    public LocalDate getInternEnd() { return internEnd; }
    public void setInternEnd(LocalDate internEnd) { this.internEnd = internEnd; }

    public BatchStatus getStatus() { return status; }
    public void setStatus(BatchStatus status) { this.status = status; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
