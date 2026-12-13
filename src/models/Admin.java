package models;

import java.time.LocalDateTime;
public class Admin extends User {

    private String officeLocation;

    public Admin() {
        super();
        setRole(UserRole.ADMIN);
    }

    public Admin(String universityId, String fullName, String email,
                 String passwordHash, String officeLocation, String phone) {
        super(universityId, fullName, email, passwordHash, UserRole.ADMIN, phone);
        this.officeLocation = officeLocation;
    }

    public Admin(int userId, String universityId, String fullName, String email,
                 String passwordHash, String officeLocation, String phone, LocalDateTime createdAt) {
        super(userId, universityId, fullName, email, passwordHash, UserRole.ADMIN, phone, createdAt);
        this.officeLocation = officeLocation;
    }

    @Override
    public String getDashboardTitle() {
        return "Admin Verification Portal - " + getFullName();
    }

    @Override
    public boolean canVerifyClaims() {
        return true;
    }

    @Override
    public String generateSummary() {
        return super.generateSummary() + " | Office: " + (officeLocation != null ? officeLocation : "Security Desk");
    }

    public String getOfficeLocation() {
        return officeLocation;
    }

    public void setOfficeLocation(String officeLocation) {
        this.officeLocation = officeLocation;
    }
}
