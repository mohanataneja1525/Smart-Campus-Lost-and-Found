package demos;

import collections.CampusDataCache;
import console.ConsoleApp;
import dao.ClaimDAO;
import dao.FoundItemDAO;
import dao.LostItemDAO;
import dao.MatchDAO;
import dao.NotificationDAO;
import dao.UserDAO;
import exceptions.DuplicateReportException;
import exceptions.InvalidClaimException;
import exceptions.InvalidItemException;
import exceptions.UserNotFoundException;
import filehandling.ActivityLogger;
import filehandling.ByteStreamBackupUtil;
import filehandling.CsvHandler;
import filehandling.ReportFileExporter;
import filehandling.TokenConfigParser;
import generics.GenericCollectionUtils;
import generics.InMemoryItemRepository;
import generics.ServiceResponse;
import models.Admin;
import models.CampusItem;
import models.Claim;
import models.ClaimStatus;
import models.FoundItem;
import models.ItemStatus;
import models.LostItem;
import models.MatchLevel;
import models.MatchResult;
import models.Notification;
import models.PublicFoundItemView;
import models.Student;
import models.User;
import services.AuthService;
import services.ClaimService;
import services.ItemService;
import services.ItemStreamService;
import services.MatchingService;
import services.ReportService;
import threads.BackgroundMatcherThread;
import threads.DashboardStatsTask;
import threads.NotificationBroker;
import threads.ThreadCoordinator;
import utilities.ValidationUtil;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Comprehensive Unit & Integration Verification Suite covering:
 *  - Input validation & edge cases
 *  - File-backed DAO CRUD & corruption resilience
 *  - RBAC, security, duplicate guards, and competing claim closure
 *  - Collections Framework, Generics, Streams & 2D Reports
 *  - File I/O (CsvHandler, ReportFileExporter, ByteStreamBackupUtil, TokenConfigParser, ActivityLogger)
 *  - Multithreading (BackgroundMatcherThread, DashboardStatsTask, NotificationBroker wait/notifyAll)
 *  - ConsoleApp Admin Dashboard, Backup, and EOF safety
 */
public class ComprehensiveVerificationTest {

    private static final String TEST_ROOT = "data/test_comprehensive";
    private static final String TEST_STORE = TEST_ROOT + "/store";
    private static final String TEST_IO = TEST_ROOT + "/io";

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("====================================================");
        System.out.println("  COMPREHENSIVE UNIT & INTEGRATION VERIFICATION");
        System.out.println("====================================================");

        try {
            deleteDir(new File(TEST_ROOT));

            testValidationAndExceptions();
            testDaoCrudAndResilience();
            testAuthAndRbacSecurity();
            testMatchingAndClaimEdgeCases();
            testCollectionsGenericsAndStreams();
            testFileHandlingUtilities();
            testMultithreadingAndBroker();
            testConsoleAdminDashboardBackupAndEof();
        } catch (Exception e) {
            failed++;
            System.out.println("  [FAIL] Unexpected exception: " + e.getMessage());
            e.printStackTrace();
        } finally {
            deleteDir(new File(TEST_ROOT));
        }

        System.out.println("\n====================================================");
        System.out.println("  COMPREHENSIVE SUITE SUMMARY: PASSED=" + passed + ", FAILED=" + failed);
        System.out.println("====================================================");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testValidationAndExceptions() {
        System.out.println("\n[1] Validation & Edge Cases...");
        boolean spaceEmailRejected = false;
        try {
            ValidationUtil.validateEmail("bad user@campus.edu");
        } catch (IllegalArgumentException e) {
            spaceEmailRejected = true;
        }
        assertCheck(spaceEmailRejected, "Email containing spaces is rejected");

        boolean badPhoneRejected = false;
        try {
            ValidationUtil.validatePhone("abc-123");
        } catch (IllegalArgumentException e) {
            badPhoneRejected = true;
        }
        boolean goodPhoneAccepted = true;
        try {
            ValidationUtil.validatePhone("+91 98765-43210");
            ValidationUtil.validatePhone("");
        } catch (IllegalArgumentException e) {
            goodPhoneAccepted = false;
        }
        assertCheck(badPhoneRejected && goodPhoneAccepted,
                "Phone validation rejects invalid strings and accepts valid/optional numbers");

        boolean blankPassRejected = false;
        try {
            ValidationUtil.validatePlainPassword("      ");
        } catch (IllegalArgumentException e) {
            blankPassRejected = true;
        }
        assertCheck(blankPassRejected, "Whitespace-only password is rejected");
    }

    private static void testDaoCrudAndResilience() throws Exception {
        System.out.println("\n[2] File-Backed DAO CRUD, Duplicate Guards & Resilience...");
        String daoDir = TEST_STORE + "/dao";
        UserDAO userDAO = new UserDAO(daoDir);
        LostItemDAO lostDAO = new LostItemDAO(daoDir);
        FoundItemDAO foundDAO = new FoundItemDAO(daoDir);

        // Append a corrupted line to lost_items.dat and verify reload still keeps valid rows
        try (FileWriter fw = new FileWriter(new File(daoDir, "lost_items.dat"), StandardCharsets.UTF_8, true)) {
            fw.write("CORRUPT|BAD|LINE\n");
        }
        LostItemDAO reloadedLost = new LostItemDAO(daoDir);
        assertCheck(reloadedLost.findAll().size() == 2,
                "Corrupted line in lost_items.dat is skipped without losing valid records");

        // Duplicate report guard
        LostItem dupLost = new LostItem(2, "Black Leather Wallet", "Wallet",
                "Duplicate wallet report", "Central Library", LocalDate.now().minusDays(2), "");
        boolean dupLostBlocked = false;
        try {
            lostDAO.insert(dupLost);
        } catch (DuplicateReportException e) {
            dupLostBlocked = true;
        }
        assertCheck(dupLostBlocked, "LostItemDAO blocks duplicate active reports");

        // Invalid status on FoundItem (OPEN is only for LostItem)
        boolean badFoundStatusBlocked = false;
        try {
            FoundItem badFound = new FoundItem(3, "Test Keys", "Keys", "Desc", "Gate", LocalDate.now(), "", false);
            badFound.setStatus(ItemStatus.OPEN);
            foundDAO.insert(badFound);
        } catch (InvalidItemException e) {
            badFoundStatusBlocked = true;
        }
        assertCheck(badFoundStatusBlocked, "FoundItemDAO rejects OPEN status");

        // Update and delete round-trip
        LostItem added = new LostItem(2, "Scientific Calculator", "Electronics",
                "Casio fx-991EX black", "Lab 3", LocalDate.now(), "Name scratched");
        int newId = lostDAO.insert(added);
        added.setLocation("Lab 4");
        boolean updated = lostDAO.update(added);
        LostItem fetched = lostDAO.findById(newId);
        boolean deleted = lostDAO.deleteById(newId);
        assertCheck(updated && fetched != null && "Lab 4".equals(fetched.getLocation()) && deleted && lostDAO.findById(newId) == null,
                "LostItemDAO insert, update, findById, and deleteById persist cleanly");

        // UserNotFoundException check
        boolean missingUserThrown = false;
        try {
            userDAO.findByUniversityId("NO_SUCH_ID");
        } catch (UserNotFoundException e) {
            missingUserThrown = true;
        }
        assertCheck(missingUserThrown, "UserDAO throws UserNotFoundException for unknown ID");
    }

    private static void testAuthAndRbacSecurity() throws Exception {
        System.out.println("\n[3] AuthService & Role-Based Access Control...");
        String rbacDir = TEST_STORE + "/rbac";
        UserDAO userDAO = new UserDAO(rbacDir);
        LostItemDAO lostDAO = new LostItemDAO(rbacDir);
        FoundItemDAO foundDAO = new FoundItemDAO(rbacDir);
        CampusDataCache cache = new CampusDataCache();

        AuthService auth = new AuthService(userDAO);
        ItemService itemService = new ItemService(lostDAO, foundDAO, cache);

        User student = auth.login("aarav@campus.edu", "Student@123");
        boolean wrongPassBlocked = false;
        try {
            auth.login("25CSE001", "WrongPass!");
        } catch (UserNotFoundException e) {
            wrongPassBlocked = true;
        }
        assertCheck(student instanceof Student && wrongPassBlocked,
                "AuthService supports email login and rejects wrong passwords");

        boolean studentDeleteBlocked = false;
        try {
            itemService.deleteFoundItemAuthorized(student, 1);
        } catch (InvalidClaimException e) {
            studentDeleteBlocked = true;
        }
        boolean studentFullFoundBlocked = false;
        try {
            itemService.getAllFoundItemsAuthorized(student);
        } catch (InvalidClaimException e) {
            studentFullFoundBlocked = true;
        }
        PublicFoundItemView pub = itemService.getPublicFoundItemById(1);
        assertCheck(studentDeleteBlocked && studentFullFoundBlocked
                        && pub != null && "Central Library (Area)".equals(pub.getApproximateLocation()),
                "ItemService blocks Student admin actions and restricts FoundItem location to area");
    }

    private static void testMatchingAndClaimEdgeCases() throws Exception {
        System.out.println("\n[4] Smart Matching & Claim Verification Edge Cases...");
        String claimDir = TEST_STORE + "/claims";
        UserDAO userDAO = new UserDAO(claimDir);
        LostItemDAO lostDAO = new LostItemDAO(claimDir);
        FoundItemDAO foundDAO = new FoundItemDAO(claimDir);
        MatchDAO matchDAO = new MatchDAO(claimDir);
        ClaimDAO claimDAO = new ClaimDAO(claimDir);
        NotificationDAO notifDAO = new NotificationDAO(claimDir);
        CampusDataCache cache = new CampusDataCache();

        MatchingService matching = new MatchingService(lostDAO, foundDAO, matchDAO, cache);
        ClaimService claimService = new ClaimService(claimDAO, foundDAO, lostDAO, matchDAO, notifDAO, userDAO, cache);

        User owner = userDAO.findByUniversityId("25CSE001"); // userId 2
        User finder = userDAO.findByUniversityId("25CSE002"); // userId 3
        User admin = userDAO.findByUniversityId("ADM001");    // userId 1

        // Matching score sanity: seeded Lost#1 (Black Leather Wallet) vs Found#1 (Black Wallet)
        LostItem l1 = lostDAO.findById(1);
        FoundItem f1 = foundDAO.findById(1);
        double score = matching.calculateScore(l1, f1);
        List<MatchResult> runResults = matching.runFullMatching();
        assertCheck(score >= 50.0 && !runResults.isEmpty() && foundDAO.findById(1).getStatus() == ItemStatus.MATCHED,
                "MatchingService computes >=50% score and sets MATCHED (never RETURNED)");

        // Self-claim blocked (finder userId 3 cannot claim Found#1 which they reported)
        boolean selfClaimBlocked = false;
        try {
            claimService.submitClaim(finder, null, 1, "I found this wallet myself and want to claim.");
        } catch (InvalidClaimException e) {
            selfClaimBlocked = true;
        }
        assertCheck(selfClaimBlocked, "ClaimService blocks self-claim by finder");

        // Linking another student's LostItem blocked
        LostItem finderLost = new LostItem(finder.getUserId(), "Blue Umbrella", "Other",
                "Foldable umbrella", "Gate", LocalDate.now(), "");
        int finderLostId = lostDAO.insert(finderLost);
        boolean foreignLostLinkBlocked = false;
        try {
            claimService.submitClaim(owner, finderLostId, 1, "Black leather wallet with metro card.");
        } catch (InvalidClaimException e) {
            foreignLostLinkBlocked = true;
        }
        assertCheck(foreignLostLinkBlocked, "ClaimService blocks linking another student's LostItem");

        // Register a 3rd student who also submits a competing PENDING claim on Found#1
        AuthService auth = new AuthService(userDAO);
        Student competingStudent = auth.registerStudent("25CSE003", "Rohan Verma", "rohan@campus.edu",
                "Student@123", "CSE", "9000000004").getData();

        Claim ownerClaim = claimService.submitClaim(owner, 1, 1, "Contains ID 25CSE001 and blue keychain loop.").getData();
        Claim competingClaim = claimService.submitClaim(competingStudent, null, 1, "I think this black wallet might be mine.").getData();

        // Admin approves ownerClaim -> Found#1 and Lost#1 become RETURNED, competingClaim auto-closed!
        claimService.verifyClaim(admin, ownerClaim.getClaimId(), true, "ID verified at security desk");
        Claim reloadedCompeting = claimDAO.findById(competingClaim.getClaimId());
        assertCheck(foundDAO.findById(1).getStatus() == ItemStatus.RETURNED
                        && lostDAO.findById(1).getStatus() == ItemStatus.RETURNED
                        && reloadedCompeting != null && reloadedCompeting.getStatus() == ClaimStatus.REJECTED,
                "Approving a claim marks items RETURNED and auto-closes competing PENDING claims");

        // Claiming an already RETURNED FoundItem is blocked
        boolean returnedClaimBlocked = false;
        try {
            claimService.submitClaim(competingStudent, null, 1, "Trying to claim already returned wallet.");
        } catch (InvalidClaimException e) {
            returnedClaimBlocked = true;
        }
        assertCheck(returnedClaimBlocked, "ClaimService blocks claiming an already RETURNED item");
    }

    private static void testCollectionsGenericsAndStreams() {
        System.out.println("\n[5] Collections, Generics, Streams & 2D Reports...");
        CampusDataCache cache = new CampusDataCache();
        LostItem l1 = new LostItem(1, 2, "Earbuds", "Electronics", "White case", "Library", LocalDate.now(), "", ItemStatus.OPEN, null);
        FoundItem f1 = new FoundItem(1, 3, "Earbuds", "Electronics", "White case", "Library", LocalDate.now(), "Desk", true, ItemStatus.AVAILABLE, null);
        cache.refreshItems(Collections.singletonList(l1), Collections.singletonList(f1));

        List<MatchResult> matches = new ArrayList<>();
        matches.add(new MatchResult(1, 1, 92.0));
        matches.add(new MatchResult(2, 1, 25.0));
        int pruned = cache.pruneMatchesBelowThreshold(matches, 30.0);
        cache.refreshMatches(matches);
        assertCheck(pruned == 1 && matches.size() == 1
                        && cache.getCategoryCounts().get("Electronics") == 2
                        && cache.getSortedLocations().contains("Library")
                        && cache.getHighestScoringMatch(matches).getMatchScore() == 92.0,
                "CampusDataCache Iterator.remove(), TreeMap, TreeSet, and PriorityQueue/max work");

        InMemoryItemRepository<LostItem> repo = new InMemoryItemRepository<>();
        repo.save(l1);
        List<String> summaries = GenericCollectionUtils.extractSummaries(repo.findAll());
        List<CampusItem> broader = new ArrayList<>();
        GenericCollectionUtils.copyLostItems(broader, repo.findAll());
        ServiceResponse<String> okResp = ServiceResponse.ok("Done", "OK");
        assertCheck(repo.count() == 1 && summaries.size() == 1 && broader.size() == 1 && okResp.isSuccess(),
                "Generics Repository, bounded wildcards (? extends / ? super), and ServiceResponse work");

        ItemStreamService streamSvc = new ItemStreamService();
        List<LostItem> nullSafe = streamSvc.filterByCategory(null, "Wallet");
        List<LostItem> page = streamSvc.getPaginatedItems(Collections.singletonList(l1), 1, 5);
        Map<String, Long> grouped = streamSvc.countByCategory(Collections.singletonList(l1));
        assertCheck(nullSafe.isEmpty() && page.size() == 1 && grouped.get("Electronics") == 1L,
                "ItemStreamService handles null inputs safely and paginates/groups items");

        ReportService reportSvc = new ReportService();
        int[][] matrix = reportSvc.buildCategoryStatusMatrix(
                Collections.singletonList(l1), Collections.singletonList(f1), Arrays.asList("Electronics", "Wallet"));
        String reportText = reportSvc.generateFormattedRecoveryReport(null, null, null, null, Arrays.asList("Wallet"));
        assertCheck(matrix[0][0] == 1 && matrix[0][1] == 1 && reportText.contains("RECOVERY & ANALYTICS REPORT"),
                "ReportService 2D matrix and null-safe formatted report generation work");
    }

    private static void testFileHandlingUtilities() throws Exception {
        System.out.println("\n[6] File Handling (CSV, Report, ByteStream, StreamTokenizer, ActivityLogger)...");
        CsvHandler csv = new CsvHandler();
        String lostCsv = TEST_IO + "/lost_export.csv";
        LostItem item = new LostItem(1, 2, "Notebook, Java", "Books",
                "Spiral \"Core Java\" notebook", "Block A", LocalDate.now().minusDays(1), "Blue pen", ItemStatus.OPEN, null);
        int exported = csv.exportLostItems(Collections.singletonList(item), lostCsv);
        CsvHandler.CsvImportResult<LostItem> imported = csv.importLostItems(lostCsv);

        boolean missingCsvThrown = false;
        try {
            csv.importLostItems(TEST_IO + "/nonexistent.csv");
        } catch (FileNotFoundException e) {
            missingCsvThrown = true;
        }
        assertCheck(exported == 1 && imported.getItems().size() == 1
                        && "Notebook, Java".equals(imported.getItems().get(0).getItemName())
                        && "Spiral \"Core Java\" notebook".equals(imported.getItems().get(0).getDescription())
                        && missingCsvThrown,
                "CsvHandler round-trips quoted/comma fields and throws FileNotFoundException on missing CSV");

        ReportFileExporter exporter = new ReportFileExporter();
        String reportPath = TEST_IO + "/report.txt";
        exporter.exportTextReport("Sample Campus Report", reportPath);
        String readBack = exporter.readTextReport(reportPath);

        ByteStreamBackupUtil backupUtil = new ByteStreamBackupUtil();
        String backupPath = TEST_IO + "/report_backup.txt";
        long copiedBytes = backupUtil.backupFile(reportPath, backupPath);

        String cfgPath = TEST_IO + "/rules.cfg";
        try (FileWriter fw = new FileWriter(cfgPath, StandardCharsets.UTF_8)) {
            fw.write("# Rules\ncategoryWeight 30\ndefaultDesk \"Main Gate\"\n");
        }
        TokenConfigParser parser = new TokenConfigParser();
        Map<String, Object> parsedCfg = parser.parseConfigFile(cfgPath);

        ActivityLogger logger = new ActivityLogger(TEST_IO + "/audit.log");
        logger.log("25CSE001", "Login attempt password=MySecret123");

        assertCheck(readBack.contains("Sample Campus Report")
                        && copiedBytes == new File(reportPath).length()
                        && Double.valueOf(30.0).equals(parsedCfg.get("categoryWeight"))
                        && "Main Gate".equals(parsedCfg.get("defaultDesk"))
                        && !logger.getInMemoryLog().contains("MySecret123")
                        && logger.getInMemoryLog().contains("password=[REDACTED]"),
                "ReportFileExporter, ByteStreamBackupUtil, TokenConfigParser, and ActivityLogger redaction work");
    }

    private static void testMultithreadingAndBroker() throws Exception {
        System.out.println("\n[7] Multithreading, DashboardStatsTask & NotificationBroker...");
        String threadDir = TEST_STORE + "/threads";
        LostItemDAO lostDAO = new LostItemDAO(threadDir);
        FoundItemDAO foundDAO = new FoundItemDAO(threadDir);
        MatchDAO matchDAO = new MatchDAO(threadDir);
        ClaimDAO claimDAO = new ClaimDAO(threadDir);
        CampusDataCache cache = new CampusDataCache();
        MatchingService matchingService = new MatchingService(lostDAO, foundDAO, matchDAO, cache);

        ThreadCoordinator coordinator = new ThreadCoordinator();
        AtomicInteger consumed = new AtomicInteger(0);
        coordinator.startNotificationWorker(n -> consumed.incrementAndGet(), true);
        for (int i = 1; i <= 5; i++) {
            coordinator.enqueueNotification(new Notification(2, "Async alert #" + i));
        }

        AtomicReference<DashboardStatsTask.DashboardSnapshot> snapRef = new AtomicReference<>();
        Thread dashThread = coordinator.loadDashboardStatsAsync(
                lostDAO, foundDAO, matchDAO, claimDAO, cache, snapRef::set, null);
        dashThread.join(3000);

        boolean firstMatchStarted = coordinator.triggerBackgroundMatching(matchingService, null, null);
        coordinator.awaitBackgroundMatching(3000);

        // Give producer threads brief moment to enqueue before graceful broker shutdown
        long deadline = System.currentTimeMillis() + 2000;
        while (consumed.get() < 5 && System.currentTimeMillis() < deadline) {
            Thread.sleep(20);
        }
        coordinator.shutdown(1500);

        assertCheck(snapRef.get() != null
                        && snapRef.get().getSummary().containsKey("Total Lost Items")
                        && firstMatchStarted
                        && !BackgroundMatcherThread.isMatchingRunning()
                        && consumed.get() == 5,
                "ThreadCoordinator runs DashboardStatsTask, BackgroundMatcherThread, and NotificationBroker (5/5)");
    }

    private static void testConsoleAdminDashboardBackupAndEof() {
        System.out.println("\n[8] ConsoleApp Admin Dashboard, Byte-Stream Backup & EOF Safety...");
        String consoleDir = TEST_STORE + "/console_dash";
        String consoleLog = TEST_ROOT + "/console_dash.log";
        String script = String.join("\n",
                "2", "ADM001", "Admin@123",
                "10", "6", "y",
                "0",
                "12",
                "0"
        ) + "\n";

        PrintStream originalOut = System.out;
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        try (Scanner sc = new Scanner(script);
             PrintStream cap = new PrintStream(buf, true, StandardCharsets.UTF_8)) {
            System.setOut(cap);
            ConsoleApp app = new ConsoleApp(sc, consoleDir, consoleLog);
            app.run();
        } finally {
            System.setOut(originalOut);
        }
        String out = buf.toString(StandardCharsets.UTF_8);

        // Also verify EOF (no trailing "0") exits cleanly without infinite loop
        String eofScript = "2\n25CSE001\nStudent@123\n";
        ByteArrayOutputStream eofBuf = new ByteArrayOutputStream();
        try (Scanner sc = new Scanner(eofScript);
             PrintStream cap = new PrintStream(eofBuf, true, StandardCharsets.UTF_8)) {
            System.setOut(cap);
            ConsoleApp app = new ConsoleApp(sc, consoleDir, consoleLog);
            app.run();
        } finally {
            System.setOut(originalOut);
        }
        String eofOut = eofBuf.toString(StandardCharsets.UTF_8);

        File backupDir = new File(TEST_STORE + "/backups");
        assertCheck(out.contains("Live System Dashboard")
                        && out.contains("Backed up")
                        && new File(backupDir, "users.dat.bak").exists()
                        && eofOut.contains("Goodbye!"),
                "Admin Option 6 dashboard + ByteStreamBackupUtil + clean EOF termination verified");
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
