package vn.edu.tlu.gims.entity;

import jakarta.persistence.*;
import vn.edu.tlu.gims.entity.enums.InternStatus;

import java.math.BigDecimal;

@Entity
@Table(name = "students")
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "student_code", nullable = false, unique = true, length = 30)
    private String studentCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "major_id", nullable = false)
    private Major major;

    @Column(name = "class_name", length = 40)
    private String className;

    @Column(precision = 3, scale = 2)
    private BigDecimal gpa;

    @Enumerated(EnumType.STRING)
    @Column(name = "intern_status", nullable = false, length = 30)
    private InternStatus internStatus = InternStatus.NOT_STARTED;

    @Column(name = "avatar_letter", length = 5)
    private String avatarLetter;

    @Column(name = "skills_text", length = 500)
    private String skillsText;

    @Column(length = 500)
    private String bio;

    public Student() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getStudentCode() { return studentCode; }
    public void setStudentCode(String studentCode) { this.studentCode = studentCode; }

    public Major getMajor() { return major; }
    public void setMajor(Major major) { this.major = major; }

    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }

    public BigDecimal getGpa() { return gpa; }
    public void setGpa(BigDecimal gpa) { this.gpa = gpa; }

    public InternStatus getInternStatus() { return internStatus; }
    public void setInternStatus(InternStatus internStatus) { this.internStatus = internStatus; }

    public String getAvatarLetter() { return avatarLetter; }
    public void setAvatarLetter(String avatarLetter) { this.avatarLetter = avatarLetter; }

    public String getSkillsText() { return skillsText; }
    public void setSkillsText(String skillsText) { this.skillsText = skillsText; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
}
