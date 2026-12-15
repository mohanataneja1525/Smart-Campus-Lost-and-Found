package dao;

import exceptions.DuplicateReportException;
import exceptions.StorageException;
import exceptions.UserNotFoundException;
import models.Admin;
import models.Student;
import models.User;
import models.UserRole;
import utilities.PasswordUtil;
import utilities.ValidationUtil;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * File-backed Data Access Object for registering, reading, and managing User records.
 * Uses ArrayList in memory synchronized with local storage (data/store/users.dat).
 */
public class UserDAO extends BaseDAO {

    private final List<User> users = new ArrayList<>();
    private int nextId = 1;

    public UserDAO() {
        this(DEFAULT_STORE_DIR);
    }

    public UserDAO(String storageDir) {
        super(storageDir, "users.dat");
        loadOrSeed();
    }

    private synchronized void loadOrSeed() {
        users.clear();
        nextId = 1;
        try {
            if (!storageFile.exists()) {
                seedDefaultUsers();
                saveToFile();
                return;
            }
            for (String line : readAllLines()) {
                try {
                    List<String> c = splitCells(line);
                    if (c.size() < 10) {
                        System.err.println("[UserDAO] Skipping malformed record: " + line);
                        continue;
                    }
                    int userId = Integer.parseInt(c.get(0));
                    String uniId = c.get(1);
                    String fullName = c.get(2);
                    String email = c.get(3);
                    String passwordHash = c.get(4);
                    UserRole role = UserRole.valueOf(c.get(5));
                    String department = emptyToNull(c.get(6));
                    String phone = emptyToNull(c.get(7));
                    String officeLoc = emptyToNull(c.get(8));
                    LocalDateTime createdAt = parseDateTime(c.get(9));

                    User user = (role == UserRole.ADMIN)
                            ? new Admin(userId, uniId, fullName, email, passwordHash, officeLoc, phone, createdAt)
                            : new Student(userId, uniId, fullName, email, passwordHash, department, phone, createdAt);
                    users.add(user);
                    if (userId >= nextId) {
                        nextId = userId + 1;
                    }
                } catch (Exception lineEx) {
                    System.err.println("[UserDAO] Skipping corrupted user line: " + lineEx.getMessage());
                }
            }
            if (users.isEmpty()) {
                seedDefaultUsers();
                saveToFile();
            }
        } catch (Exception e) {
            System.err.println("[UserDAO] Failed loading users.dat, seeding defaults: " + e.getMessage());
            seedDefaultUsers();
        }
    }

    private void seedDefaultUsers() {
        users.clear();
        users.add(new Admin(1, "ADM001", "Campus Security Admin", "admin@campus.edu",
                PasswordUtil.hashPassword("Admin@123"), "Main Gate Security Block", "9000000001", LocalDateTime.now()));
        users.add(new Student(2, "25CSE001", "Aarav Sharma", "aarav@campus.edu",
                PasswordUtil.hashPassword("Student@123"), "CSE (AI & ML)", "9000000002", LocalDateTime.now()));
        users.add(new Student(3, "25CSE002", "Priya Nair", "priya@campus.edu",
                PasswordUtil.hashPassword("Student@123"), "CSE (AI & ML)", "9000000003", LocalDateTime.now()));
        nextId = 4;
    }

    private void saveToFile() throws StorageException {
        List<String> lines = new ArrayList<>();
        for (User u : users) {
            String dept = (u instanceof Student) ? nullableString(((Student) u).getDepartment()) : "";
            String office = (u instanceof Admin) ? nullableString(((Admin) u).getOfficeLocation()) : "";
            lines.add(joinCells(
                    String.valueOf(u.getUserId()),
                    u.getUniversityId(),
                    u.getFullName(),
                    u.getEmail(),
                    u.getPasswordHash(),
                    u.getRole().name(),
                    dept,
                    nullableString(u.getPhone()),
                    office,
                    u.getCreatedAt() != null ? u.getCreatedAt().toString() : ""
            ));
        }
        writeAllLines(lines);
    }

    public synchronized int registerUser(User user) throws DuplicateReportException, StorageException {
        if (user == null) {
            throw new IllegalArgumentException("User object cannot be null.");
        }
        String uniId = requireText(user.getUniversityId(), "University ID");
        String fullName = requireText(user.getFullName(), "Full name");
        String email = requireText(user.getEmail(), "Email").toLowerCase();
        ValidationUtil.validateEmail(email);
        ValidationUtil.validatePhone(user.getPhone());
        String passwordHash = requireText(user.getPasswordHash(), "Password hash");
        UserRole role = user.getRole() != null ? user.getRole() : UserRole.STUDENT;

        user.setUniversityId(uniId);
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPhone(user.getPhone() != null ? user.getPhone().trim() : null);
        user.setRole(role);

        if (existsByUniversityId(uniId)) {
            throw new DuplicateReportException("An account with University ID '" + uniId + "' already exists.");
        }
        if (existsByEmail(email)) {
            throw new DuplicateReportException("An account with email '" + email + "' is already registered.");
        }

        int id = nextId++;
        user.setUserId(id);
        if (user.getCreatedAt() == null) {
            user.setCreatedAt(LocalDateTime.now());
        }
        users.add(user);
        saveToFile();
        return id;
    }

    public synchronized boolean existsByUniversityId(String universityId) {
        if (universityId == null || universityId.trim().isEmpty()) {
            return false;
        }
        String target = universityId.trim();
        for (User u : users) {
            if (target.equalsIgnoreCase(u.getUniversityId())) {
                return true;
            }
        }
        return false;
    }

    public synchronized boolean existsByEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return false;
        }
        String target = email.trim();
        for (User u : users) {
            if (target.equalsIgnoreCase(u.getEmail())) {
                return true;
            }
        }
        return false;
    }

    public synchronized User findById(int userId) throws UserNotFoundException {
        for (User u : users) {
            if (u.getUserId() == userId) {
                return u;
            }
        }
        throw new UserNotFoundException("No user found with user_id=" + userId);
    }

    public synchronized User findByUniversityId(String universityId) throws UserNotFoundException {
        if (universityId == null || universityId.trim().isEmpty()) {
            throw new UserNotFoundException("University ID cannot be empty.");
        }
        String target = universityId.trim();
        for (User u : users) {
            if (target.equalsIgnoreCase(u.getUniversityId())) {
                return u;
            }
        }
        throw new UserNotFoundException("No user found with university ID: " + universityId);
    }

    public synchronized User findByEmail(String email) throws UserNotFoundException {
        if (email == null || email.trim().isEmpty()) {
            throw new UserNotFoundException("Email cannot be empty.");
        }
        String target = email.trim();
        for (User u : users) {
            if (target.equalsIgnoreCase(u.getEmail())) {
                return u;
            }
        }
        throw new UserNotFoundException("No user found with email: " + email);
    }

    public synchronized List<User> findAll() {
        return new ArrayList<>(users);
    }

    public synchronized boolean deleteById(int userId) throws StorageException {
        for (int i = 0; i < users.size(); i++) {
            if (users.get(i).getUserId() == userId) {
                users.remove(i);
                saveToFile();
                return true;
            }
        }
        return false;
    }

    private String requireText(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be empty.");
        }
        return value.trim();
    }
}
