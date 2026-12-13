package models;

import java.time.LocalDateTime;

/**
 * Abstract base class representing a campus system user.
 * Demonstrates abstraction, encapsulation, constructors, 'this', and 'static'.
 */
public abstract class User implements Reportable {

    private static int activeSessionUserCount = 0;

    private int userId;
    private String universityId;
    private String fullName;
    private String email;
    private String passwordHash;
    private UserRole role;
    private String phone;
    private LocalDateTime createdAt;

    public User() {
        activeSessionUserCount++;
        this.createdAt = LocalDateTime.now();
    }

    public User(String universityId, String fullName, String email,
                String passwordHash, UserRole role, String phone) {
        this();
        this.universityId = universityId;
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.phone = phone;
    }

    public User(int userId, String universityId, String fullName, String email,
                String passwordHash, UserRole role, String phone, LocalDateTime createdAt) {
        this(universityId, fullName, email, passwordHash, role, phone);
        this.userId = userId;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public static int getActiveSessionUserCount() {
        return activeSessionUserCount;
    }

    public static void resetSessionUserCount() {
        activeSessionUserCount = 0;
    }

    public abstract String getDashboardTitle();

    public abstract boolean canVerifyClaims();

    @Override
    public String getReportType() {
        return role != null ? role.name() : "USER";
    }

    @Override
    public String generateSummary() {
        return String.format("[%s] %s (%s) - %s", getReportType(), fullName, universityId, email);
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getUniversityId() {
        return universityId;
    }

    public void setUniversityId(String universityId) {
        this.universityId = universityId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return generateSummary();
    }
}
