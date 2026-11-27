package vn.edu.tlu.gims.dto.application;

import jakarta.validation.constraints.NotNull;

public class ApplicationRequest {
    @NotNull(message = "Mã vị trí thực tập không được để trống")
    private Long positionId;

    private String note;

    public ApplicationRequest() {}

    public ApplicationRequest(Long positionId) {
        this.positionId = positionId;
    }

    public Long getPositionId() { return positionId; }
    public void setPositionId(Long positionId) { this.positionId = positionId; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
