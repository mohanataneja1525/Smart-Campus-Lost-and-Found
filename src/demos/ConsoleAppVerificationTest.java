package demos;

import console.ConsoleApp;
import dao.ClaimDAO;
import dao.FoundItemDAO;
import dao.LostItemDAO;
import dao.UserDAO;
import models.Claim;
import models.ClaimStatus;
import models.FoundItem;
import models.ItemStatus;
import models.LostItem;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;

/**
 * End-to-end Terminal/Console Verification Suite:
 * Drives ConsoleApp.run() via scripted Scanner input against isolated file storage,
 * testing Register, Login, Report Lost/Found, Search, Public Privacy, Smart Matching,
 * Claim Questionnaire, Admin Side-by-Side Approval, Notifications, Persistence across
 * restart, Logout, and Exit.
 */
public class ConsoleAppVerificationTest {

    private static final String TEST_DIR = "data/test_console_store";
    private static final String TEST_LOG = "data/test_console_store/test_activity.log";

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("====================================================");
        System.out.println("  CONSOLE APPLICATION END-TO-END VERIFICATION");
        System.out.println("====================================================");

        try {
            deleteDir(new File(TEST_DIR));

            String secretDesc = "SECRET_ZIP_COMPARTMENT_GOLD_COIN_999";
            String secretStorage = "VAULT_LOCKER_7";

            // Script 1: Student registers, logs in, reports Lost, logs out;
            // Finder (25CSE002) logs in, reports confidential Found, logs out;
            // Student logs in, browses Found (privacy), searches Lost, runs Matching, submits Claim, checks Admin block, exits.
            String script1 = String.join("\n",
                    // 1. Register new student
                    "1",
                    "25CSE099", "Viva Student", "viva@campus.edu", "CSE", "9876543210", "VivaPass@123", "VivaPass@123",
                    // 2. Login as 25CSE002 (finder) to report confidential found item
                    "2", "25CSE002", "Student@123",
                    // 4. Report Found Item
                    "4", "Blue Leather Wallet", "1", secretDesc, "Science Block - Room 101", "", secretStorage, "y",
                    // 12. Logout
                    "12",
                    // 2. Login as newly registered student (25CSE099)
                    "2", "25CSE099", "VivaPass@123",
                    // 3. Report matching Lost Item
                    "3", "Blue Leather Wallet", "1", "Blue leather wallet lost near Science Block", "Science Block", "", "Gold coin inside",
                    // 5. View/Search Found Items (Public Restricted View)
                    "5", "Blue", "Wallet",
                    // 6. View/Search Lost Items
                    "6", "Blue", "Wallet",
                    // 8. Find Potential Matches (100-Point Algorithm)
                    "8",
                    // 9. Submit Ownership Claim (Found #3 since 2 are seeded)
                    "9", "3", "3", "Blue", "Tommy", "Gold coin inside inner zip pocket", "College ID card", "Today at Science Block", "Can verify ID",
                    // 7. View My Reports & Claims
                    "7",
                    // 10. Attempt Admin menu without Admin login (decline login)
                    "10", "n",
                    // 0. Exit
                    "0"
            ) + "\n";

            String out1 = runConsoleScript(script1);
            assertCheck(out1.contains("Student registered successfully"),
                    "1. Student registration (25CSE099) succeeded");
            assertCheck(out1.contains("Found item reported successfully"),
                    "2. Finder reported Found item (#3)");
            assertCheck(out1.contains("Lost item reported successfully"),
                    "3. Student reported Lost item (#3)");
            assertCheck(out1.contains("Blue Leather Wallet") && out1.contains("Science Block (Area)"),
                    "4. Public Found listing displays item name & approximate area");
            assertCheck(!sectionBetween(out1, "--- Browse / Search Found Items", "Total public found items")
                            .contains(secretDesc)
                            && !sectionBetween(out1, "--- Browse / Search Found Items", "Total public found items")
                            .contains(secretStorage),
                    "5. Public Found listing hides confidential description & storage location");
            assertCheck(out1.contains("Smart Match Score:") && !sectionBetween(out1, "--- Smart Matching Engine", "[Advisory Only]").contains(secretDesc),
                    "6. Smart Matching displays score without leaking confidential Found description");
            assertCheck(out1.contains("Ownership claim #1 submitted for Admin verification."),
                    "7. Structured Ownership Claim #1 submitted with PENDING status");
            assertCheck(out1.contains("Access denied: Admin privileges are required."),
                    "8. Student blocked from Admin menu");

            // Script 2: Simulated restart (new ConsoleApp instance) -> Admin logs in, reviews side-by-side & approves Claim #1, checks reports, logs out; Student checks notifications & claim status
            String script2 = String.join("\n",
                    // 2. Login as Admin ADM001
                    "2", "ADM001", "Admin@123",
                    // 10. Admin Menu -> 1. Verify Pending Claim #1 -> Approve
                    "10", "1", "1", "A", "Verified gold coin & ID card",
                    // 10 -> 2. View All Found Items (Full Confidential Details)
                    "2",
                    // 10 -> 4. Analytics Report (no file export)
                    "4", "n",
                    // 10 -> 0. Back to Main Menu
                    "0",
                    // 12. Logout Admin
                    "12",
                    // 2. Login as Student 25CSE099
                    "2", "25CSE099", "VivaPass@123",
                    // 11. Notifications -> Mark all read
                    "11", "y",
                    // 7. View My Reports & Claims
                    "7",
                    // 0. Exit
                    "0"
            ) + "\n";

            String out2 = runConsoleScript(script2);
            assertCheck(out2.contains("SIDE-BY-SIDE VERIFICATION")
                            && out2.contains(secretDesc)
                            && out2.contains(secretStorage)
                            && out2.contains("Gold coin inside inner zip pocket"),
                    "9. Admin side-by-side verification displays complete FoundItem + claimant answers");
            assertCheck(out2.contains("Claim #1 marked as APPROVED"),
                    "10. Admin approved Claim #1");
            assertCheck(out2.contains("Claim #1 APPROVED!") && out2.contains("Marked 1 notification(s) as read."),
                    "11. Student received approval notification & marked it read");
            assertCheck(out2.contains("RECOVERY & ANALYTICS REPORT"),
                    "12. Admin generated 2D analytics recovery report");

            // Verify persistence on disk after restart
            UserDAO checkUsers = new UserDAO(TEST_DIR);
            LostItemDAO checkLost = new LostItemDAO(TEST_DIR);
            FoundItemDAO checkFound = new FoundItemDAO(TEST_DIR);
            ClaimDAO checkClaims = new ClaimDAO(TEST_DIR);

            LostItem persistedLost = checkLost.findById(3);
            FoundItem persistedFound = checkFound.findById(3);
            List<Claim> persistedClaims = checkClaims.findAll();

            assertCheck(checkUsers.existsByUniversityId("25CSE099")
                            && persistedLost != null && persistedLost.getStatus() == ItemStatus.RETURNED
                            && persistedFound != null && persistedFound.getStatus() == ItemStatus.RETURNED
                            && persistedClaims.size() == 1 && persistedClaims.get(0).getStatus() == ClaimStatus.APPROVED,
                    "13. File persistence verified across restart (user, APPROVED claim, RETURNED items)");

        } catch (Exception e) {
            failed++;
            System.out.println("  [FAIL] Unexpected exception: " + e.getMessage());
            e.printStackTrace();
        } finally {
            deleteDir(new File(TEST_DIR));
        }

        System.out.println("\n====================================================");
        System.out.println("  CONSOLE VERIFICATION SUMMARY: PASSED=" + passed + ", FAILED=" + failed);
        System.out.println("====================================================");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static String runConsoleScript(String script) {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (Scanner sc = new Scanner(script);
             PrintStream capture = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            ConsoleApp app = new ConsoleApp(sc, TEST_DIR, TEST_LOG);
            app.run();
        } finally {
            System.setOut(originalOut);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    private static String sectionBetween(String full, String startMarker, String endMarker) {
        int s = full.indexOf(startMarker);
        if (s < 0) {
            return "";
        }
        int e = full.indexOf(endMarker, s);
        return e < 0 ? full.substring(s) : full.substring(s, e);
    }

    private static void deleteDir(File dir) {
        if (dir == null || !dir.exists()) {
            return;
        }
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isDirectory()) {
                    deleteDir(f);
                } else {
                    f.delete();
                }
            }
        }
        dir.delete();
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
