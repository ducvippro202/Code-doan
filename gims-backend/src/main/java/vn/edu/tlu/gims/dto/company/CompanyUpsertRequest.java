package vn.edu.tlu.gims.dto.company;

import jakarta.validation.constraints.*;

public class CompanyUpsertRequest {

    @NotBlank(message = "Tên đầy đủ doanh nghiệp không được để trống")
    @Size(max = 200, message = "Tên doanh nghiệp tối đa 200 ký tự")
    private String name;

    @NotBlank(message = "Tên viết tắt doanh nghiệp không được để trống")
    @Size(max = 120, message = "Tên viết tắt tối đa 120 ký tự")
    private String shortName;

    @Size(max = 120, message = "Người đại diện tối đa 120 ký tự")
    private String representative;

    @Email(message = "Email liên hệ không đúng định dạng")
    @Size(max = 150, message = "Email liên hệ tối đa 150 ký tự")
    private String contactEmail;

    @Pattern(regexp = "^$|^[0-9+\\-\\s().]{8,20}$", message = "Số điện thoại phải từ 8 đến 20 ký tự số hợp lệ")
    private String phone;

    @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự")
    private String address;

    @Size(max = 200, message = "Website tối đa 200 ký tự")
    private String website;

    private Boolean approved;

    // Tùy chọn cấp tài khoản đăng nhập mới khi thêm mới hoặc cấp thêm cho DN chưa có tài khoản
    @Pattern(regexp = "^$|^[a-zA-Z0-9._-]{3,64}$", message = "Tên đăng nhập gồm 3–64 ký tự chữ không dấu, số, dấu chấm, gạch dưới hoặc gạch ngang")
    private String username;

    @Pattern(regexp = "^$|.{6,100}", message = "Mật khẩu phải từ 6 đến 100 ký tự (hoặc để trống để dùng mặc định 123456)")
    private String password;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getShortName() { return shortName; }
    public void setShortName(String shortName) { this.shortName = shortName; }

    public String getRepresentative() { return representative; }
    public void setRepresentative(String representative) { this.representative = representative; }

    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getWebsite() { return website; }
    public void setWebsite(String website) { this.website = website; }

    public Boolean getApproved() { return approved; }
    public void setApproved(Boolean approved) { this.approved = approved; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
