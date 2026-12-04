package vn.edu.tlu.gims.dto.profile;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class UpdateProfileRequest {

    @Size(max = 150, message = "Họ tên không được vượt quá 150 ký tự")
    private String fullName;

    @Email(message = "Địa chỉ email không đúng định dạng")
    @Size(max = 150, message = "Email không được vượt quá 150 ký tự")
    private String email;

    @Pattern(regexp = "^$|^[0-9+\\-\\s().]{8,20}$", message = "Số điện thoại phải từ 8 đến 20 ký tự số hợp lệ")
    private String phone;

    // Sinh viên
    @Size(max = 500, message = "Danh sách kỹ năng tối đa 500 ký tự")
    private String skillsText;

    @Size(max = 500, message = "Định hướng thực tập tối đa 500 ký tự")
    private String bio;

    // Doanh nghiệp
    @Size(max = 200, message = "Tên doanh nghiệp tối đa 200 ký tự")
    private String companyName;

    @Size(max = 120, message = "Tên viết tắt tối đa 120 ký tự")
    private String companyShortName;

    @Size(max = 120, message = "Tên người đại diện tối đa 120 ký tự")
    private String representative;

    @Email(message = "Email liên hệ doanh nghiệp không đúng định dạng")
    @Size(max = 150, message = "Email liên hệ tối đa 150 ký tự")
    private String contactEmail;

    @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự")
    private String address;

    @Size(max = 200, message = "Website tối đa 200 ký tự")
    private String website;

    public UpdateProfileRequest() {}

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getSkillsText() { return skillsText; }
    public void setSkillsText(String skillsText) { this.skillsText = skillsText; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getCompanyShortName() { return companyShortName; }
    public void setCompanyShortName(String companyShortName) { this.companyShortName = companyShortName; }

    public String getRepresentative() { return representative; }
    public void setRepresentative(String representative) { this.representative = representative; }

    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getWebsite() { return website; }
    public void setWebsite(String website) { this.website = website; }
}
