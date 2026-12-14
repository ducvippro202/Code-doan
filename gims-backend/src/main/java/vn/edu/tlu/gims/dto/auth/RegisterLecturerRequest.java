package vn.edu.tlu.gims.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RegisterLecturerRequest {

    @NotBlank(message = "Họ và tên giảng viên không được để trống")
    @Size(max = 150, message = "Họ và tên tối đa 150 ký tự")
    private String fullName;

    @NotBlank(message = "Email trường không được để trống")
    @Email(message = "Email trường không đúng định dạng")
    @Size(max = 64, message = "Email trường tối đa 64 ký tự")
    @Pattern(
            regexp = "(?i)^[a-zA-Z0-9._%+-]+@tlu\\.edu\\.vn$",
            message = "Vui lòng sử dụng email trường Đại học Thủy Lợi (@tlu.edu.vn)"
    )
    private String email;

    @NotBlank(message = "Mật khẩu không được để trống")
    @Size(min = 6, max = 100, message = "Mật khẩu phải từ 6 đến 100 ký tự")
    private String password;

    @Size(max = 30, message = "Mã giảng viên tối đa 30 ký tự")
    @Pattern(
            regexp = "^$|^[a-zA-Z0-9._-]{2,30}$",
            message = "Mã giảng viên chỉ gồm chữ không dấu, số, dấu chấm hoặc gạch ngang (2–30 ký tự)"
    )
    private String lecturerCode;

    @Size(max = 60, message = "Học vị tối đa 60 ký tự")
    private String degree;

    @Size(max = 150, message = "Khoa / Bộ môn tối đa 150 ký tự")
    private String department;

    @Pattern(regexp = "^$|^[0-9+\\-\\s().]{8,20}$", message = "Số điện thoại phải từ 8 đến 20 ký tự số hợp lệ")
    private String phone;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getLecturerCode() { return lecturerCode; }
    public void setLecturerCode(String lecturerCode) { this.lecturerCode = lecturerCode; }

    public String getDegree() { return degree; }
    public void setDegree(String degree) { this.degree = degree; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
}
