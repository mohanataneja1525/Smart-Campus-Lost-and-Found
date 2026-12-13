package services;

import dao.UserDAO;
import exceptions.DuplicateReportException;
import exceptions.InvalidClaimException;
import exceptions.StorageException;
import exceptions.UserNotFoundException;
import generics.ServiceResponse;
import models.Admin;
import models.Student;
import models.User;
import utilities.PasswordUtil;

/**
 * Handles user registration, PBKDF2 password verification, and role-based access control.
 */
public class AuthService {

    private final UserDAO userDAO;
    private User currentUser;

    public AuthService() {
        this.userDAO = new UserDAO();
    }

    public AuthService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public ServiceResponse<Student> registerStudent(String universityId, String fullName, String email,
                                                    String plainPassword, String department, String phone)
            throws DuplicateReportException, StorageException {
        validatePlainPassword(plainPassword);
        String hashed = PasswordUtil.hashPassword(plainPassword);
        Student student = new Student(universityId, fullName, email, hashed, department, phone);
        int userId = userDAO.registerUser(student);
        student.setUserId(userId);
        return ServiceResponse.ok("Student registered successfully with ID #" + userId, student);
    }

    public ServiceResponse<Admin> registerAdmin(String universityId, String fullName, String email,
                                                String plainPassword, String officeLocation, String phone)
            throws DuplicateReportException, StorageException {
        validatePlainPassword(plainPassword);
        String hashed = PasswordUtil.hashPassword(plainPassword);
        Admin admin = new Admin(universityId, fullName, email, hashed, officeLocation, phone);
        int userId = userDAO.registerUser(admin);
        admin.setUserId(userId);
        return ServiceResponse.ok("Admin registered successfully with ID #" + userId, admin);
    }

    /**
     * Authenticates a user by universityId or email and plaintext password using salted PBKDF2 verification.
     */
    public User login(String identifier, String plainPassword)
            throws UserNotFoundException {
        if (identifier == null || identifier.trim().isEmpty()) {
            throw new UserNotFoundException("University ID or Email is required.");
        }
        if (plainPassword == null || plainPassword.isEmpty()) {
            throw new UserNotFoundException("Password is required.");
        }

        String trimmed = identifier.trim();
        User user = trimmed.contains("@")
                ? userDAO.findByEmail(trimmed)
                : userDAO.findByUniversityId(trimmed);

        if (!PasswordUtil.verifyPassword(plainPassword, user.getPasswordHash())) {
            throw new UserNotFoundException("Invalid password for: " + trimmed);
        }
        this.currentUser = user;
        return user;
    }

    public java.util.List<User> getAllUsers() {
        return userDAO.findAll();
    }

    public void logout() {
        this.currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public boolean isAdmin() {
        return currentUser != null && currentUser.canVerifyClaims();
    }

    public void requireAdmin(User user) throws InvalidClaimException {
        if (user == null || !user.canVerifyClaims()) {
            throw new InvalidClaimException("Access denied: Admin privileges are required.");
        }
    }

    public boolean deleteUser(int userId) throws StorageException {
        return userDAO.deleteById(userId);
    }

    private void validatePlainPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters long.");
        }
    }
}
