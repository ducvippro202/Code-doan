package vn.edu.tlu.gims.dto.batch;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public class BatchRequest {
    @NotBlank(message = "Tên đợt đăng ký không được để trống")
    private String name;

    @NotBlank(message = "Tên học kỳ rút gọn không được để trống")
    private String shortName;

    @NotNull(message = "Ngày mở đăng ký không được để trống")
    private LocalDate regStart;

    @NotNull(message = "Hạn đăng ký không được để trống")
    private LocalDate regEnd;

    @NotNull(message = "Ngày bắt đầu thực tập không được để trống")
    private LocalDate internStart;

    @NotNull(message = "Ngày kết thúc thực tập không được để trống")
    private LocalDate internEnd;

    private String status;
    private String note;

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

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
