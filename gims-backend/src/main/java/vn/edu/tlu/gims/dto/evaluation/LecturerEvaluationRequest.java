package vn.edu.tlu.gims.dto.evaluation;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class LecturerEvaluationRequest {
    @NotNull(message = "Điểm giảng viên không được để trống")
    @DecimalMin(value = "0.0", message = "Điểm giảng viên phải từ 0 đến 10")
    @DecimalMax(value = "10.0", message = "Điểm giảng viên phải từ 0 đến 10")
    private BigDecimal lecturerScore;

    private String lecturerComment;

    public BigDecimal getLecturerScore() { return lecturerScore; }
    public void setLecturerScore(BigDecimal lecturerScore) { this.lecturerScore = lecturerScore; }

    public String getLecturerComment() { return lecturerComment; }
    public void setLecturerComment(String lecturerComment) { this.lecturerComment = lecturerComment; }
}
