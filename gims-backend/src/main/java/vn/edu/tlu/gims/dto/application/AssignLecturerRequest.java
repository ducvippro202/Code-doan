package vn.edu.tlu.gims.dto.application;

import jakarta.validation.constraints.NotNull;

public class AssignLecturerRequest {

    @NotNull(message = "Vui lòng chọn giảng viên hướng dẫn")
    private Long lecturerId;

    public Long getLecturerId() { return lecturerId; }
    public void setLecturerId(Long lecturerId) { this.lecturerId = lecturerId; }
}
