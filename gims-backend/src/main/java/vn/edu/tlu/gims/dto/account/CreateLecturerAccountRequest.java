package vn.edu.tlu.gims.dto.account;

import jakarta.validation.constraints.*;

public class CreateLecturerAccountRequest {

    @NotBlank(message = "Họ và tên giảng viên không được để trống")
    @Size(max = 150, message = "Họ và tên tối đa 150 ký tự")
    private String fullName;

    @NotBlank(message = "Tên đăng nhập không được để trống")
    @Pattern(regexp = "^[a-zA-Z0-9._-]{3,64}$", message = "Tên đăng nhập gồm 3–64 ký tự chữ không dấu, số, dấu chấm, gạch dưới hoặc gạch ngang")
    private String username;

    @Pattern(regexp = "^$|.{6,100}", message = "Mật khẩu phải từ 6 đến 100 ký tự (hoặc để trống để dùng mặc định)")
    private String password;

    @NotBlank(message = "Mã giảng viên không được để trống")
    @Size(max = 30, message = "Mã giảng viên tối đa 30 ký tự")
    private String lecturerCode;

    @Size(max = 60, message = "Học vị tối đa 60 ký tự")
    private String degree;

    @Size(max = 150, message = "Khoa / Bộ môn tối đa 150 ký tự")
    private String department;

    @Email(message = "Email không đúng định dạng")
    @Size(max = 150, message = "Email tối đa 150 ký tự")
    private String email;

    @Pattern(regexp = "^$|^[0-9+\\-\\s().]{8,20}$", message = "Số điện thoại phải từ 8 đến 20 ký tự số hợp lệ")
    private String phone;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getLecturerCode() { return lecturerCode; }
    public void setLecturerCode(String lecturerCode) { this.lecturerCode = lecturerCode; }

    public String getDegree() { return degree; }
    public void setDegree(String degree) { this.degree = degree; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
}
