package vn.edu.tlu.gims.dto.account;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class UpdateStudentAccountRequest {

    @NotBlank(message = "Họ và tên sinh viên không được để trống")
    @Size(max = 150, message = "Họ và tên tối đa 150 ký tự")
    private String fullName;

    @NotBlank(message = "Mã số sinh viên không được để trống")
    @Size(max = 30, message = "Mã số sinh viên tối đa 30 ký tự")
    private String studentCode;

    @NotNull(message = "Vui lòng chọn chuyên ngành đào tạo")
    private Long majorId;

    @Size(max = 40, message = "Tên lớp tối đa 40 ký tự")
    private String className;

    @DecimalMin(value = "0.00", message = "GPA phải từ 0.00 đến 4.00")
    @DecimalMax(value = "4.00", message = "GPA phải từ 0.00 đến 4.00")
    private BigDecimal gpa;

    @Email(message = "Email không đúng định dạng")
    @Size(max = 150, message = "Email tối đa 150 ký tự")
    private String email;

    @Pattern(regexp = "^$|^[0-9+\\-\\s().]{8,20}$", message = "Số điện thoại phải từ 8 đến 20 ký tự số hợp lệ")
    private String phone;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getStudentCode() { return studentCode; }
    public void setStudentCode(String studentCode) { this.studentCode = studentCode; }

    public Long getMajorId() { return majorId; }
    public void setMajorId(Long majorId) { this.majorId = majorId; }

    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }

    public BigDecimal getGpa() { return gpa; }
    public void setGpa(BigDecimal gpa) { this.gpa = gpa; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
}
