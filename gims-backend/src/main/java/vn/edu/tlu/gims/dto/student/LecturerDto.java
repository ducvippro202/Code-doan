package vn.edu.tlu.gims.dto.student;

import vn.edu.tlu.gims.entity.Lecturer;

public class LecturerDto {
    private Long id;
    private String lecturerCode;
    private String fullName;
    private String degree;
    private String department;

    public static LecturerDto fromEntity(Lecturer l) {
        LecturerDto dto = new LecturerDto();
        dto.setId(l.getId());
        dto.setLecturerCode(l.getLecturerCode());
        dto.setFullName(l.getUser().getFullName());
        dto.setDegree(l.getDegree());
        dto.setDepartment(l.getDepartment());
        return dto;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getLecturerCode() { return lecturerCode; }
    public void setLecturerCode(String lecturerCode) { this.lecturerCode = lecturerCode; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getDegree() { return degree; }
    public void setDegree(String degree) { this.degree = degree; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
}
