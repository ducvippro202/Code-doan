package vn.edu.tlu.gims.dto.company;

import vn.edu.tlu.gims.entity.Company;

public class CompanyDto {
    private Long id;
    private String name;
    private String shortName;
    private String address;
    private String website;
    private String contactEmail;
    private String representative;
    private boolean approved;
    private Long userId;
    private String username;
    private String phone;
    private Boolean active;

    public static CompanyDto fromEntity(Company c) {
        CompanyDto dto = new CompanyDto();
        dto.setId(c.getId());
        dto.setName(c.getName());
        dto.setShortName(c.getShortName());
        dto.setAddress(c.getAddress() != null ? c.getAddress() : "");
        dto.setWebsite(c.getWebsite());
        dto.setContactEmail(c.getContactEmail() != null ? c.getContactEmail() : "");
        dto.setRepresentative(c.getRepresentative() != null ? c.getRepresentative() : "");
        dto.setApproved(c.isApproved());
        if (c.getUser() != null) {
            dto.setUserId(c.getUser().getId());
            dto.setUsername(c.getUser().getUsername());
            dto.setPhone(c.getUser().getPhone());
            dto.setActive(c.getUser().isActive());
        }
        return dto;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getShortName() { return shortName; }
    public void setShortName(String shortName) { this.shortName = shortName; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getWebsite() { return website; }
    public void setWebsite(String website) { this.website = website; }

    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }

    public String getRepresentative() { return representative; }
    public void setRepresentative(String representative) { this.representative = representative; }

    public boolean isApproved() { return approved; }
    public void setApproved(boolean approved) { this.approved = approved; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
}
