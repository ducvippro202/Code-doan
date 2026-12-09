package vn.edu.tlu.gims.dto.student;

import jakarta.validation.constraints.NotBlank;

public class UpdateInternStatusRequest {

    @NotBlank(message = "Trạng thái thực tập không được để trống")
    private String internStatus;

    public String getInternStatus() { return internStatus; }
    public void setInternStatus(String internStatus) { this.internStatus = internStatus; }
}
