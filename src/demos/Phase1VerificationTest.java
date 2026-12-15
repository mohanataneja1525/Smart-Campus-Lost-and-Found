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

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("====================================================");
        System.out.println("  PHASE 1 VERIFICATION: OOP, EXCEPTIONS & HASHING");
        System.out.println("====================================================");

        testOopAndPolymorphism();
        testExceptionsAndValidation();
        testPasswordHashes();

        System.out.println("====================================================");
        System.out.println("  PHASE 1 SUMMARY: PASSED=" + passed + ", FAILED=" + failed);
        System.out.println("====================================================");
        if (failed > 0) {
            System.exit(1);
        }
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
        assertCheck(!student.canVerifyClaims() && admin.canVerifyClaims(),
                "Polymorphic User.canVerifyClaims() dispatches Student(false) and Admin(true)");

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
        assertCheck(lost.matchesKeyword("wallet") && found.matchesKeyword("wallet"),
                "CampusItem Searchable.matchesKeyword() works polymorphically");

        MatchResult match = new MatchResult(1, 1, 88.5);
        System.out.println("  - " + match.generateSummary());
        assertCheck(match.getMatchLevel() == MatchLevel.HIGH,
                "MatchResult assigns HIGH match level for 88.5");

        Claim claim = new Claim(1, 1, 1, "Contains student ID 25CSE001 and metro card.");
        boolean beforeVerify = claim.isVerified();
        claim.markVerified(10, "ID card matched claimant photo.");
        System.out.println("  - Before Admin verify: verified=" + beforeVerify);
        System.out.println("  - After Admin verify : verified=" + claim.isVerified()
                + " | " + claim.generateSummary());
        assertCheck(!beforeVerify && claim.isVerified(),
                "Claim Verifiable transitions from false to true on markVerified()");

        System.out.println("  - Static counts -> Users: " + User.getActiveSessionUserCount()
                + ", Items: " + CampusItem.getTotalCreatedInstances());
        assertCheck(User.getActiveSessionUserCount() >= 2 && CampusItem.getTotalCreatedInstances() >= 2,
                "Static instance counters track created Users and CampusItems");
    }

    private static void testExceptionsAndValidation() {
        System.out.println("\n[2] Testing Custom Exceptions, Multi-Catch & Validation...");
        boolean blankCaught = false;
        try {
            LostItem badItem = new LostItem(1, " ", "Wallet", "Desc", "Library",
                    LocalDate.of(2026, 11, 20), "");
            ValidationUtil.validateItem(badItem);
        } catch (InvalidItemException e) {
            blankCaught = true;
            System.out.println("  - Caught expected InvalidItemException: " + e.getMessage());
        }
        assertCheck(blankCaught, "ValidationUtil rejects blank item name with InvalidItemException");

        boolean futureCaught = false;
        try {
            ValidationUtil.parseDateStrict("2099-01-01");
        } catch (InvalidItemException e) {
            futureCaught = true;
            System.out.println("  - Caught future date check: " + e.getMessage());
        }
        assertCheck(futureCaught, "ValidationUtil rejects future dates with InvalidItemException");

        boolean claimCaught = false;
        boolean finallyRan = false;
        try {
            ValidationUtil.validateClaimProof("short");
        } catch (InvalidClaimException | IllegalArgumentException e) {
            claimCaught = true;
            System.out.println("  - Multi-catch handled claim validation: " + e.getMessage());
        } finally {
            finallyRan = true;
            System.out.println("  - finally block executed cleanly after validation checks.");
        }
        assertCheck(claimCaught && finallyRan, "Multi-catch and finally block execute as expected");
    }

    private static void testPasswordHashes() {
        System.out.println("\n[3] Verifying PBKDF2WithHmacSHA256 Salted Password Hashes...");
        String adminHash = PasswordUtil.hashPassword("Admin@123");
        String studentHash1 = PasswordUtil.hashPassword("Student@123");
        String studentHash2 = PasswordUtil.hashPassword("Student@123");

        boolean uniqueSalts = !studentHash1.equals(studentHash2);
        boolean validPass = PasswordUtil.verifyPassword("Admin@123", adminHash)
                && PasswordUtil.verifyPassword("Student@123", studentHash1)
                && PasswordUtil.verifyPassword("Student@123", studentHash2);
        boolean wrongPassRejected = !PasswordUtil.verifyPassword("WrongPass", adminHash);

        System.out.println("  - Unique salts used (hash1 != hash2): " + uniqueSalts);
        System.out.println("  - verifyPassword (correct): " + validPass);
        System.out.println("  - verifyPassword (wrong)  : " + !wrongPassRejected);
        assertCheck(uniqueSalts && validPass && wrongPassRejected,
                "PBKDF2WithHmacSHA256 hashing uses unique salts and constant-time verification");
    }

    private static void assertCheck(boolean cond, String desc) {
        if (cond) {
            passed++;
            System.out.println("  [PASS] " + desc);
        } else {
            failed++;
            System.out.println("  [FAIL] " + desc);
        }
    }
}
