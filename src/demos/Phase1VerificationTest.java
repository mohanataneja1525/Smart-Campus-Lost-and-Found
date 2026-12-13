package demos;

import exceptions.InvalidClaimException;
import exceptions.InvalidItemException;
import models.*;
import utilities.PasswordUtil;
import utilities.ValidationUtil;

import java.time.LocalDate;

/**
 * Phase 1 Verification Runner (Core Java):
 * Tests OOP models, polymorphism, interfaces, wrappers, custom exceptions,
 * input validation, and salted PBKDF2 password hashing.
 */
public class Phase1VerificationTest {

    public static void main(String[] args) {
        System.out.println("====================================================");
        System.out.println("  PHASE 1 VERIFICATION: OOP, EXCEPTIONS & HASHING");
        System.out.println("====================================================");

        testOopAndPolymorphism();
        testExceptionsAndValidation();
        testPasswordHashes();

        System.out.println("====================================================");
        System.out.println("  PHASE 1 VERIFICATION FINISHED");
        System.out.println("====================================================");
    }

    private static void testOopAndPolymorphism() {
        System.out.println("\n[1] Testing OOP Hierarchy, Polymorphism & Interfaces...");
        User student = new Student("25CSE001", "Aarav Sharma", "aarav@campus.edu",
                PasswordUtil.hashPassword("Student@123"), "CSE (AI & ML)", "9000000002");
        User admin = new Admin("ADM001", "Campus Security Admin", "admin@campus.edu",
                PasswordUtil.hashPassword("Admin@123"), "Main Gate Security Block", "9000000001");

        User[] users = {student, admin};
        for (User u : users) {
            System.out.println("  - " + u.getDashboardTitle()
                    + " | canVerifyClaims=" + u.canVerifyClaims());
        }

        LostItem lost = new LostItem(1, "Black Wallet", "Wallet",
                "Leather wallet with university ID inside", "Central Library",
                LocalDate.of(2026, 11, 20), "Blue keychain attached");
        FoundItem found = new FoundItem(2, "Black Leather Wallet", "Wallet",
                "Found near Library 2nd floor reading table", "Central Library",
                LocalDate.of(2026, 11, 21), "Main Gate Security Desk", Boolean.TRUE);

        CampusItem[] items = {lost, found};
        for (CampusItem item : items) {
            System.out.println("  - " + item.generateSummary()
                    + " | matches('wallet')=" + item.matchesKeyword("wallet"));
        }

        MatchResult match = new MatchResult(1, 1, 88.5);
        System.out.println("  - " + match.generateSummary());

        Claim claim = new Claim(1, 1, 1, "Contains student ID 25CSE001 and metro card.");
        System.out.println("  - Before Admin verify: verified=" + claim.isVerified());
        claim.markVerified(10, "ID card matched claimant photo.");
        System.out.println("  - After Admin verify : verified=" + claim.isVerified()
                + " | " + claim.generateSummary());

        System.out.println("  - Static counts -> Users: " + User.getActiveSessionUserCount()
                + ", Items: " + CampusItem.getTotalCreatedInstances());
    }

    private static void testExceptionsAndValidation() {
        System.out.println("\n[2] Testing Custom Exceptions, Multi-Catch & Validation...");
        try {
            LostItem badItem = new LostItem(1, " ", "Wallet", "Desc", "Library",
                    LocalDate.of(2026, 11, 20), "");
            ValidationUtil.validateItem(badItem);
            System.out.println("  ERROR: Expected InvalidItemException was not thrown!");
        } catch (InvalidItemException e) {
            System.out.println("  - Caught expected InvalidItemException: " + e.getMessage());
        }

        try {
            ValidationUtil.parseDateStrict("2099-01-01");
        } catch (InvalidItemException e) {
            System.out.println("  - Caught future date check: " + e.getMessage());
        }

        try {
            ValidationUtil.validateClaimProof("short");
        } catch (InvalidClaimException | IllegalArgumentException e) {
            System.out.println("  - Multi-catch handled claim validation: " + e.getMessage());
        } finally {
            System.out.println("  - finally block executed cleanly after validation checks.");
        }
    }

    private static void testPasswordHashes() {
        System.out.println("\n[3] Verifying PBKDF2WithHmacSHA256 Salted Password Hashes...");
        String adminHash = PasswordUtil.hashPassword("Admin@123");
        String studentHash1 = PasswordUtil.hashPassword("Student@123");
        String studentHash2 = PasswordUtil.hashPassword("Student@123");

        System.out.println("  - Unique salts used (hash1 != hash2): " + !studentHash1.equals(studentHash2));
        System.out.println("  - verifyPassword (correct): "
                + (PasswordUtil.verifyPassword("Admin@123", adminHash)
                && PasswordUtil.verifyPassword("Student@123", studentHash1)
                && PasswordUtil.verifyPassword("Student@123", studentHash2)));
        System.out.println("  - verifyPassword (wrong)  : "
                + PasswordUtil.verifyPassword("WrongPass", adminHash));
    }
}
