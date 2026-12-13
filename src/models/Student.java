package models;

import java.time.LocalDateTime;

/**
 * Represents a university Student who can report lost/found items and submit claims.
 */
public class Student extends User {

    private String department;

    public Student() {
        super();
        setRole(UserRole.STUDENT);
    }

    public Student(String universityId, String fullName, String email,
                   String passwordHash, String department, String phone) {
        super(universityId, fullName, email, passwordHash, UserRole.STUDENT, phone);
        this.department = department;
    }

    public Student(int userId, String universityId, String fullName, String email,
                   String passwordHash, String department, String phone, LocalDateTime createdAt) {
        super(userId, universityId, fullName, email, passwordHash, UserRole.STUDENT, phone, createdAt);
        this.department = department;
    }

    @Override
    public String getDashboardTitle() {
        return "Student Portal - " + getFullName() + " (" + getUniversityId() + ")";
    }

    @Override
    public boolean canVerifyClaims() {
        return false;
    }

    @Override
    public String generateSummary() {
        return super.generateSummary() + " | Dept: " + (department != null ? department : "N/A");
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }
}
