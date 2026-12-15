package console;

import collections.CampusDataCache;
import dao.ClaimDAO;
import dao.FoundItemDAO;
import dao.LostItemDAO;
import dao.MatchDAO;
import dao.NotificationDAO;
import dao.UserDAO;
import exceptions.InvalidClaimException;
import exceptions.InvalidItemException;
import filehandling.ActivityLogger;
import filehandling.ByteStreamBackupUtil;
import filehandling.CsvHandler;
import filehandling.ReportFileExporter;
import generics.ServiceResponse;
import models.AdminClaimReviewData;
import models.Claim;
import models.ClaimOwnershipDetails;
import models.ClaimStatus;
import models.FoundItem;
import models.ItemStatus;
import models.LostItem;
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
import threads.DashboardStatsTask;
import threads.ThreadCoordinator;
import utilities.ValidationUtil;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Menu-driven Terminal/Console interface for the Smart Campus Lost & Found Management System.
 * Uses Scanner for input, System.out for output, Java Collections + local files for storage,
 * and enforces the Limited Public Information Policy for Found Items.
 */
public class ConsoleApp {

    private static final String[] CATEGORIES = {
            "Wallet", "ID Card", "Electronics", "Books", "Keys", "Clothing", "Accessories", "Other"
    };

    private final Scanner scanner;
    private final String storageDir;
    private final CampusDataCache cache = new CampusDataCache();
    private final UserDAO userDAO;
    private final LostItemDAO lostItemDAO;
    private final FoundItemDAO foundItemDAO;
    private final MatchDAO matchDAO;
    private final ClaimDAO claimDAO;
    private final NotificationDAO notificationDAO;

    private final AuthService authService;
    private final ItemService itemService;
    private final MatchingService matchingService;
    private final ClaimService claimService;
    private final ItemStreamService streamService = new ItemStreamService();
    private final ReportService reportService = new ReportService();
    private final CsvHandler csvHandler = new CsvHandler();
    private final ReportFileExporter reportExporter = new ReportFileExporter();
    private final ByteStreamBackupUtil backupUtil = new ByteStreamBackupUtil();
    private final ActivityLogger activityLogger;
    private final ThreadCoordinator threadCoordinator = new ThreadCoordinator();

    public ConsoleApp(Scanner scanner) {
        this(scanner, "data/store", ActivityLogger.DEFAULT_LOG_PATH);
    }

    public ConsoleApp(Scanner scanner, String storageDir, String logPath) {
        this.scanner = scanner;
        this.storageDir = (storageDir == null || storageDir.trim().isEmpty()) ? "data/store" : storageDir.trim();
        this.userDAO = new UserDAO(this.storageDir);
        this.lostItemDAO = new LostItemDAO(this.storageDir);
        this.foundItemDAO = new FoundItemDAO(this.storageDir);
        this.matchDAO = new MatchDAO(this.storageDir);
        this.claimDAO = new ClaimDAO(this.storageDir);
        this.notificationDAO = new NotificationDAO(this.storageDir);

        this.authService = new AuthService(userDAO);
        this.itemService = new ItemService(lostItemDAO, foundItemDAO, cache);
        this.matchingService = new MatchingService(lostItemDAO, foundItemDAO, matchDAO, cache);
        this.claimService = new ClaimService(
                claimDAO, foundItemDAO, lostItemDAO, matchDAO, notificationDAO, userDAO, cache);
        this.activityLogger = new ActivityLogger(logPath);

        this.itemService.syncCache();
        this.threadCoordinator.startNotificationWorker(notification ->
                cache.recordActivity("Async notification queued for User#" + notification.getUserId()), true);
    }

    public void run() {
        boolean running = true;
        while (running) {
            printMainMenu();
            if (!scanner.hasNextLine()) {
                break; // Clean exit on EOF instead of infinite loop
            }
            String choice = readLine("Enter choice: ");
            switch (choice) {
                case "1":
                    handleRegister();
                    break;
                case "2":
                    handleLogin();
                    break;
                case "3":
                    handleReportLostItem();
                    break;
                case "4":
                    handleReportFoundItem();
                    break;
                case "5":
                    handleViewSearchFoundItems();
                    break;
                case "6":
                    handleViewSearchLostItems();
                    break;
                case "7":
                    handleViewMyReportsAndClaims();
                    break;
                case "8":
                    handleFindMatches();
                    break;
                case "9":
                    handleSubmitClaim();
                    break;
                case "10":
                    handleAdminMenu();
                    break;
                case "11":
                    handleNotifications();
                    break;
                case "12":
                    handleLogout();
                    break;
                case "0":
                    running = false;
                    break;
                default:
                    System.out.println("Invalid option. Please choose 0-12.");
            }
        }
        shutdown();
        System.out.println("Thank you for using Smart Campus Lost & Found. Goodbye!");
    }

    public void shutdown() {
        threadCoordinator.shutdown(1500);
    }

    private void printMainMenu() {
        User current = authService.getCurrentUser();
        String userText = current == null
                ? "Not logged in"
                : current.getFullName() + " (" + current.getUniversityId() + ") [" + current.getRole() + "]";
        int unread = current == null ? 0 : claimService.getUnreadNotifications(current.getUserId()).size();

        System.out.println();
        System.out.println("============================================================");
        System.out.println("   SMART CAMPUS LOST & FOUND MANAGEMENT SYSTEM (CONSOLE)");
        System.out.println("============================================================");
        System.out.println(" Current User         : " + userText);
        if (current != null) {
            System.out.println(" Unread Notifications : " + unread);
        }
        System.out.println("------------------------------------------------------------");
        System.out.println("  1. Register (Student)");
        System.out.println("  2. Login (Student / Admin)");
        System.out.println("  3. Report Lost Item");
        System.out.println("  4. Report Found Item");
        System.out.println("  5. View / Search Found Items (Public Restricted View)");
        System.out.println("  6. View / Search Lost Items");
        System.out.println("  7. View My Reports & Claims");
        System.out.println("  8. Find Potential Matches (100-Point Algorithm)");
        System.out.println("  9. Submit Ownership Claim");
        System.out.println(" 10. Admin Verification Menu");
        System.out.println(" 11. Notifications");
        System.out.println(" 12. Logout");
        System.out.println("  0. Exit");
        System.out.println("============================================================");
    }

    private void handleRegister() {
        System.out.println("\n--- Student Registration ---");
        try {
            String uniId = readLine("University ID (e.g. 25CSE010): ");
            String fullName = readLine("Full Name: ");
            String email = readLine("Campus Email: ");
            String dept = readLine("Department: ");
            String phone = readLine("Phone: ");
            String password = readLine("Password (min 6 chars): ");
            String confirm = readLine("Confirm Password: ");

            if (!password.equals(confirm)) {
                System.out.println("Error: Passwords do not match.");
                return;
            }
            ServiceResponse<Student> resp = authService.registerStudent(
                    uniId, fullName, email, password, dept, phone);
            logEvent("Registered student " + uniId);
            System.out.println("SUCCESS: " + resp.getMessage());
        } catch (Exception e) {
            System.out.println("Registration failed: " + e.getMessage());
        }
    }

    private void handleLogin() {
        System.out.println("\n--- Account Login ---");
        System.out.println("Demo accounts -> Student: 25CSE001 / Student@123 | Admin: ADM001 / Admin@123");
        try {
            String idOrEmail = readLine("University ID or Email: ");
            String password = readLine("Password: ");
            User user = authService.login(idOrEmail, password);
            logEvent("Logged in (" + user.getRole() + ")");
            System.out.println("SUCCESS: " + user.getDashboardTitle());
        } catch (Exception e) {
            System.out.println("Login failed: " + e.getMessage());
        }
    }

    private void handleReportLostItem() {
        User current = requireLoggedIn();
        if (current == null) {
            return;
        }
        System.out.println("\n--- Report Lost Item ---");
        try {
            String name = readLine("Item Name: ");
            String category = promptCategory();
            String description = readLine("Description: ");
            String location = readLine("Location Lost: ");
            LocalDate date = promptDate("Date Lost (YYYY-MM-DD, Enter for today): ");
            String marks = readLine("Distinctive Marks (optional): ");

            LostItem lost = new LostItem(current.getUserId(), name, category, description, location, date, marks);
            ServiceResponse<LostItem> resp = itemService.reportLostItem(lost);
            logEvent("Reported lost item #" + resp.getData().getItemId() + " (" + name + ")");
            System.out.println("SUCCESS: " + resp.getMessage());
        } catch (Exception e) {
            System.out.println("Could not save lost item: " + e.getMessage());
        }
    }

    private void handleReportFoundItem() {
        User current = requireLoggedIn();
        if (current == null) {
            return;
        }
        System.out.println("\n--- Report Found Item ---");
        try {
            String name = readLine("Item Name: ");
            String category = promptCategory();
            String description = readLine("Confidential Description (hidden from public student search): ");
            String location = readLine("Exact Location Found: ");
            LocalDate date = promptDate("Date Found (YYYY-MM-DD, Enter for today): ");
            String storage = readLine("Storage Location (Enter for 'Campus Security Desk'): ");
            String handedInput = readLine("Handed to Campus Security Desk? (y/n): ");
            boolean handed = handedInput.equalsIgnoreCase("y") || handedInput.equalsIgnoreCase("yes");

            FoundItem found = new FoundItem(current.getUserId(), name, category, description,
                    location, date, storage, Boolean.valueOf(handed));
            ServiceResponse<FoundItem> resp = itemService.reportFoundItem(found);
            logEvent("Reported found item #" + resp.getData().getItemId() + " (" + name + ")");
            System.out.println("SUCCESS: " + resp.getMessage());
        } catch (Exception e) {
            System.out.println("Could not save found item: " + e.getMessage());
        }
    }

    private void handleViewSearchFoundItems() {
        System.out.println("\n--- Browse / Search Found Items (Public Restricted View) ---");
        System.out.println("Policy: Confidential descriptions, contents, storage locations & finder info are hidden.");
        String keyword = readLine("Filter keyword (Enter to show all): ");
        String category = readLine("Filter category (Enter for all): ");

        List<PublicFoundItemView> list = itemService.getPublicFoundItems();
        int count = 0;
        System.out.printf("%-4s | %-24s | %-12s | %-28s | %-10s | %-10s%n",
                "ID", "Item Name", "Category", "Approximate Area", "Date Found", "Status");
        System.out.println("----------------------------------------------------------------------------------------------------");
        for (PublicFoundItemView pf : list) {
            boolean kwOk = pf.matchesKeyword(keyword);
            boolean catOk = category.isEmpty()
                    || (pf.getCategory() != null && pf.getCategory().equalsIgnoreCase(category));
            if (kwOk && catOk) {
                System.out.printf("%-4d | %-24s | %-12s | %-28s | %-10s | %-10s%n",
                        pf.getFoundId(),
                        truncate(pf.getItemName(), 24),
                        truncate(pf.getCategory(), 12),
                        truncate(pf.getApproximateLocation(), 28),
                        pf.getFoundDate(),
                        pf.getStatus());
                count++;
            }
        }
        System.out.println("Total public found items shown: " + count);
    }

    private void handleViewSearchLostItems() {
        System.out.println("\n--- Browse / Search Lost Items ---");
        String keyword = readLine("Filter keyword (Enter to show all): ");
        String category = readLine("Filter category (Enter for all): ");

        List<LostItem> items = streamService.filterByCategory(itemService.getAllLostItems(),
                category.isEmpty() ? "ALL" : category);
        items = streamService.filterWithRule(items, item -> item.matchesKeyword(keyword));
        items = streamService.sortByDateNewestFirst(items);

        if (items.isEmpty()) {
            System.out.println("No matching lost items found.");
            return;
        }
        for (LostItem l : items) {
            System.out.println("  " + l.generateSummary() + " | Desc: " + l.getDescription());
        }
        System.out.println("Total lost items shown: " + items.size());
    }

    private void handleViewMyReportsAndClaims() {
        User current = requireLoggedIn();
        if (current == null) {
            return;
        }
        System.out.println("\n--- My Reports & Ownership Claims ---");
        List<LostItem> myLost = itemService.getLostItemsByUser(current.getUserId());
        List<FoundItem> myFound = itemService.getFoundItemsByUser(current.getUserId());

        System.out.println("[My Lost Reports: " + myLost.size() + "]");
        for (LostItem l : myLost) {
            System.out.println("  " + l.generateSummary());
        }

        System.out.println("[My Found Reports: " + myFound.size() + "]");
        for (FoundItem f : myFound) {
            System.out.println("  " + f.generateSummary());
        }

        try {
            List<Claim> myClaims = claimService.getClaimsForUser(current);
            System.out.println("[Claims: " + myClaims.size() + "]");
            for (Claim c : myClaims) {
                System.out.println("  " + c.generateSummary()
                        + (c.getReviewNotes() != null ? " | Notes: " + c.getReviewNotes() : ""));
            }
        } catch (InvalidClaimException e) {
            System.out.println("Could not load claims: " + e.getMessage());
        }
    }

    private void handleFindMatches() {
        User current = requireLoggedIn();
        if (current == null) {
            return;
        }
        System.out.println("\n--- Smart Matching Engine (100-Point Scoring) ---");
        System.out.println("Running background matcher thread...");

        AtomicReference<List<MatchResult>> matchHolder = new AtomicReference<>(new ArrayList<>());
        AtomicReference<Exception> errorHolder = new AtomicReference<>();

        boolean started = threadCoordinator.triggerBackgroundMatching(
                matchingService,
                matchHolder::set,
                errorHolder::set
        );
        if (!started) {
            System.out.println("Matching is already running; fetching latest stored results...");
            matchHolder.set(matchingService.getAllMatches());
        } else {
            try {
                threadCoordinator.awaitBackgroundMatching(5000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        if (errorHolder.get() != null) {
            System.out.println("Matching error: " + errorHolder.get().getMessage());
            return;
        }

        List<MatchResult> allMatches = matchingService.getAllMatches();
        if (current.canVerifyClaims()) {
            // Admin sees full match breakdown
            Map<Integer, LostItem> lostMap = new HashMap<>();
            for (LostItem l : itemService.getAllLostItems()) {
                lostMap.put(l.getItemId(), l);
            }
            Map<Integer, FoundItem> foundMap = new HashMap<>();
            for (FoundItem f : itemService.getAllFoundItems()) {
                foundMap.put(f.getItemId(), f);
            }
            if (allMatches.isEmpty()) {
                System.out.println("No matches >= 30% found.");
                return;
            }
            for (MatchResult m : allMatches) {
                LostItem l = lostMap.get(m.getLostId());
                FoundItem f = foundMap.get(m.getFoundId());
                if (l != null && f != null) {
                    System.out.println("  " + m.generateSummary() + " -> "
                            + l.getItemName() + " <-> " + f.getItemName());
                    System.out.println("     " + matchingService.explainScore(l, f));
                }
            }
        } else {
            // Student sees ONLY matches for their own lost items paired with restricted PublicFoundItemView
            Set<Integer> myLostIds = new HashSet<>();
            Map<Integer, LostItem> myLostMap = new HashMap<>();
            for (LostItem l : itemService.getLostItemsByUser(current.getUserId())) {
                myLostIds.add(l.getItemId());
                myLostMap.put(l.getItemId(), l);
            }
            Map<Integer, PublicFoundItemView> publicFoundMap = new HashMap<>();
            for (PublicFoundItemView pf : itemService.getPublicFoundItems()) {
                publicFoundMap.put(pf.getFoundId(), pf);
            }
            int shown = 0;
            for (MatchResult m : allMatches) {
                if (m.getLostId() != null && myLostIds.contains(m.getLostId())) {
                    LostItem l = myLostMap.get(m.getLostId());
                    PublicFoundItemView pf = publicFoundMap.get(m.getFoundId());
                    if (pf != null) {
                        System.out.println("------------------------------------------------------------");
                        System.out.println(matchingService.explainPublicMatch(l, pf, m));
                        shown++;
                    }
                }
            }
            if (shown == 0) {
                System.out.println("No matches found yet for your lost reports.");
            }
        }
        System.out.println("\n[Advisory Only] Matching score does NOT prove ownership. Admin verification is compulsory.");
    }

    private void handleSubmitClaim() {
        User current = requireLoggedIn();
        if (current == null) {
            return;
        }
        if (current.canVerifyClaims()) {
            System.out.println("Admins verify claims and cannot submit student ownership claims.");
            return;
        }
        System.out.println("\n--- Submit Ownership Claim ---");
        List<PublicFoundItemView> available = new ArrayList<>();
        for (PublicFoundItemView pf : itemService.getPublicFoundItems()) {
            if (pf.getStatus() != ItemStatus.RETURNED) {
                available.add(pf);
            }
        }
        if (available.isEmpty()) {
            System.out.println("No unreturned found items are currently available to claim.");
            return;
        }
        System.out.println("Available Found Items (Public Restricted View):");
        for (PublicFoundItemView pf : available) {
            System.out.println("  " + pf);
        }

        try {
            int foundId = readInt("Enter Found Item ID to claim: ");
            PublicFoundItemView selected = itemService.getPublicFoundItemById(foundId);
            if (selected == null) {
                System.out.println("Found item #" + foundId + " not found.");
                return;
            }
            if (selected.getStatus() == ItemStatus.RETURNED) {
                System.out.println("Found item #" + foundId + " has already been returned and cannot be claimed.");
                return;
            }

            List<LostItem> myLost = itemService.getLostItemsByUser(current.getUserId());
            Integer lostId = null;
            if (!myLost.isEmpty()) {
                System.out.println("Your Lost Reports (optional link):");
                for (LostItem l : myLost) {
                    System.out.println("  #" + l.getItemId() + " - " + l.getItemName());
                }
                String lostInput = readLine("Linked Lost Item ID (Enter for None): ");
                if (!lostInput.isEmpty()) {
                    int candidateLostId = Integer.parseInt(lostInput);
                    boolean owned = false;
                    for (LostItem l : myLost) {
                        if (l.getItemId() == candidateLostId) {
                            owned = true;
                            break;
                        }
                    }
                    if (!owned) {
                        System.out.println("Invalid Lost Item ID: #" + candidateLostId + " does not belong to you.");
                        return;
                    }
                    lostId = Integer.valueOf(candidateLostId);
                }
            }

            System.out.println("\nPlease answer the ownership verification questions (do not guess):");
            String color = readLine("1. Item Colour*: ");
            String brand = readLine("2. Brand / Make (if applicable): ");
            String features = readLine("3. Distinctive Identifying Features (min 5 chars)*: ");
            String catLower = selected.getCategory() != null ? selected.getCategory().toLowerCase() : "";
            String contentsPrompt = catLower.contains("wallet") || catLower.contains("bag")
                    ? "4. What was inside the item?*: "
                    : "4. Contents / Included Accessories (if applicable): ";
            String contents = readLine(contentsPrompt);
            String lostWhereWhen = readLine("5. Approximate Date & Place Lost*: ");
            String extraProof = readLine("6. Additional Ownership Proof: ");

            ClaimOwnershipDetails details = new ClaimOwnershipDetails(
                    color, brand, features, contents, lostWhereWhen, extraProof);
            ServiceResponse<Claim> resp = claimService.submitStructuredClaim(
                    current, lostId, foundId, details);
            threadCoordinator.enqueueNotification(
                    new Notification(current.getUserId(), "Claim #" + resp.getData().getClaimId() + " submitted."));
            logEvent("Submitted Claim #" + resp.getData().getClaimId() + " for Found #" + foundId);
            System.out.println("SUCCESS: " + resp.getMessage());
        } catch (NumberFormatException e) {
            System.out.println("Invalid numeric ID entered.");
        } catch (Exception e) {
            System.out.println("Claim submission failed: " + e.getMessage());
        }
    }

    private void handleAdminMenu() {
        User current = authService.getCurrentUser();
        if (current == null || !current.canVerifyClaims()) {
            System.out.println("\n--- Admin Access Required ---");
            String ans = readLine("Login with Admin credentials now? (y/n): ");
            if (!ans.equalsIgnoreCase("y") && !ans.equalsIgnoreCase("yes")) {
                System.out.println("Access denied: Admin privileges are required.");
                return;
            }
            handleLogin();
            current = authService.getCurrentUser();
            if (current == null || !current.canVerifyClaims()) {
                System.out.println("Access denied: Logged-in account is not an Admin.");
                return;
            }
        }

        boolean inAdmin = true;
        while (inAdmin) {
            System.out.println("\n================ ADMIN VERIFICATION MENU ================");
            System.out.println(" 1. Review & Verify Pending Claims (Side-by-Side)");
            System.out.println(" 2. View All Found Items (Full Confidential Details)");
            System.out.println(" 3. View All Claims & Registered Users");
            System.out.println(" 4. Generate Analytics Report & Export (.txt)");
            System.out.println(" 5. CSV Export / Import");
            System.out.println(" 6. Live System Dashboard & Data Backup");
            System.out.println(" 0. Back to Main Menu");
            System.out.println("=========================================================");

            if (!scanner.hasNextLine()) {
                break;
            }
            String ch = readLine("Admin choice: ");
            switch (ch) {
                case "1":
                    handleAdminVerifyClaim(current);
                    break;
                case "2":
                    handleAdminViewFullFoundItems(current);
                    break;
                case "3":
                    handleAdminViewClaimsAndUsers(current);
                    break;
                case "4":
                    handleAdminReports();
                    break;
                case "5":
                    handleAdminCsv(current);
                    break;
                case "6":
                    handleAdminDashboardAndBackup(current);
                    break;
                case "0":
                    inAdmin = false;
                    break;
                default:
                    System.out.println("Invalid Admin option.");
            }
        }
    }

    private void handleAdminDashboardAndBackup(User admin) {
        System.out.println("\n--- Live System Dashboard (Async Stats + Collections Cache) ---");
        AtomicReference<DashboardStatsTask.DashboardSnapshot> holder = new AtomicReference<>();
        AtomicReference<Exception> errHolder = new AtomicReference<>();
        Thread loader = threadCoordinator.loadDashboardStatsAsync(
                lostItemDAO, foundItemDAO, matchDAO, claimDAO, cache,
                holder::set, errHolder::set);
        try {
            loader.join(3000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (errHolder.get() != null) {
            System.out.println("Failed loading dashboard stats: " + errHolder.get().getMessage());
            return;
        }
        DashboardStatsTask.DashboardSnapshot snap = holder.get();
        if (snap != null) {
            for (Map.Entry<String, Object> entry : snap.getSummary().entrySet()) {
                System.out.printf("  %-24s : %s%n", entry.getKey(), entry.getValue());
            }
        }
        System.out.println("  Category Counts (TreeMap) : " + cache.getCategoryCounts());
        System.out.println("  Locations (TreeSet)       : " + cache.getSortedLocations());
        List<MatchResult> top = cache.getTopMatches(3);
        System.out.println("  Top Matches (PriorityQ)   : " + (top.isEmpty() ? "None" : top.size() + " candidate(s)"));
        for (MatchResult m : top) {
            System.out.println("    " + m.generateSummary());
        }

        String backup = readLine("Create byte-stream backup of data store (.dat files)? (y/n): ");
        if (backup.equalsIgnoreCase("y") || backup.equalsIgnoreCase("yes")) {
            File storeFolder = new File(storageDir);
            File backupFolder = new File(storeFolder.getParentFile() != null
                    ? new File(storeFolder.getParentFile(), "backups").getPath()
                    : "data/backups");
            String[] dataFiles = {"users.dat", "lost_items.dat", "found_items.dat",
                    "matches.dat", "claims.dat", "notifications.dat"};
            int backedUp = 0;
            long totalBytes = 0L;
            for (String fileName : dataFiles) {
                File src = new File(storeFolder, fileName);
                if (src.exists() && src.isFile()) {
                    File dest = new File(backupFolder, fileName + ".bak");
                    try {
                        long bytes = backupUtil.backupFile(src.getPath(), dest.getPath());
                        backedUp++;
                        totalBytes += bytes;
                    } catch (IOException e) {
                        System.out.println("  Backup failed for " + fileName + ": " + e.getMessage());
                    }
                }
            }
            logEvent("Admin " + admin.getUniversityId() + " backed up " + backedUp + " file(s)");
            System.out.println("Backed up " + backedUp + " file(s) (" + totalBytes + " bytes) -> " + backupFolder.getPath());
        }
    }

    private void handleAdminVerifyClaim(User admin) {
        List<Claim> pending = claimService.getPendingClaims();
        if (pending.isEmpty()) {
            System.out.println("No PENDING claims require verification.");
            return;
        }
        System.out.println("\nPending Claims:");
        for (Claim c : pending) {
            System.out.println("  " + c.generateSummary());
        }
        try {
            int claimId = readInt("Enter Claim ID to review: ");
            AdminClaimReviewData review = claimService.getAdminClaimReviewData(admin, claimId);
            FoundItem found = review.getFullFoundItem();
            Claim claim = review.getClaim();

            System.out.println("\n================ SIDE-BY-SIDE VERIFICATION ================");
            System.out.println("[CONFIDENTIAL FOUND ITEM DETAILS]");
            if (found != null) {
                System.out.println("  Found #" + found.getItemId() + ": " + found.getItemName()
                        + " (" + found.getCategory() + ")");
                System.out.println("  Exact Location : " + found.getLocation());
                System.out.println("  Date Found     : " + found.getEventDate());
                System.out.println("  Storage Desk   : " + found.getStorageLocation());
                System.out.println("  At Security    : " + found.getHandedToSecurity());
                System.out.println("  Full Desc/Clues: " + found.getDescription());
            }
            System.out.println("\n[CLAIMANT OWNERSHIP ANSWERS]");
            if (review.getClaimant() != null) {
                System.out.println("  Claimant: " + review.getClaimant().getFullName()
                        + " (" + review.getClaimant().getUniversityId() + ")");
            }
            System.out.println(claim.getProofDescription());
            System.out.println("===========================================================");

            if (claim.getStatus() != ClaimStatus.PENDING) {
                System.out.println("Claim #" + claimId + " is already " + claim.getStatus() + ".");
                return;
            }
            String decision = readLine("Decision - [A]pprove / [R]eject / [C]ancel: ").toUpperCase();
            if ("C".equals(decision)) {
                return;
            }
            boolean approve;
            if ("A".equals(decision)) {
                approve = true;
            } else if ("R".equals(decision)) {
                approve = false;
            } else {
                System.out.println("Cancelled.");
                return;
            }
            String notes = readLine("Admin Review Notes: ");
            ServiceResponse<Claim> resp = claimService.verifyClaim(admin, claimId, approve, notes);
            logEvent("Verified Claim #" + claimId + " -> " + (approve ? "APPROVED" : "REJECTED"));
            System.out.println("SUCCESS: " + resp.getMessage());
        } catch (NumberFormatException e) {
            System.out.println("Invalid numeric Claim ID.");
        } catch (Exception e) {
            System.out.println("Verification failed: " + e.getMessage());
        }
    }

    private void handleAdminViewFullFoundItems(User admin) {
        try {
            List<FoundItem> full = itemService.getAllFoundItemsAuthorized(admin);
            System.out.println("\n--- All Found Items (Admin Confidential View: " + full.size() + ") ---");
            for (FoundItem f : full) {
                System.out.println("  " + f.generateSummary());
                System.out.println("     Desc: " + f.getDescription()
                        + " | AtSecurity=" + f.getHandedToSecurity()
                        + " | FinderUserId=#" + f.getUserId());
            }
        } catch (Exception e) {
            System.out.println("Access denied: " + e.getMessage());
        }
    }

    private void handleAdminViewClaimsAndUsers(User admin) {
        try {
            List<Claim> allClaims = claimService.getClaimsForUser(admin);
            System.out.println("\n--- All Claims (" + allClaims.size() + ") ---");
            for (Claim c : allClaims) {
                System.out.println("  " + c.generateSummary()
                        + (c.getReviewNotes() != null ? " | Notes: " + c.getReviewNotes() : ""));
            }
            List<User> allUsers = authService.getAllUsers();
            System.out.println("\n--- Registered Users (" + allUsers.size() + ") ---");
            for (User u : allUsers) {
                System.out.println("  #" + u.getUserId() + " " + u.generateSummary());
            }
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void handleAdminReports() {
        List<LostItem> lost = itemService.getAllLostItems();
        List<FoundItem> found = itemService.getAllFoundItems();
        List<MatchResult> matches = matchingService.getAllMatches();
        List<Claim> claims = claimService.getAllClaims();
        List<String> categories = new ArrayList<>(cache.getCategories());

        String report = reportService.generateFormattedRecoveryReport(lost, found, matches, claims, categories);
        System.out.println("\n" + report);

        String save = readLine("Export report to data/exports/recovery_report.txt? (y/n): ");
        if (save.equalsIgnoreCase("y") || save.equalsIgnoreCase("yes")) {
            try {
                reportExporter.exportTextReport(report, "data/exports/recovery_report.txt");
                logEvent("Exported recovery report to data/exports/recovery_report.txt");
                System.out.println("Saved -> data/exports/recovery_report.txt");
            } catch (IOException e) {
                System.out.println("Export failed: " + e.getMessage());
            }
        }
    }

    private void handleAdminCsv(User admin) {
        System.out.println("\n--- Admin CSV Export / Import ---");
        System.out.println("1. Export Lost Items CSV (data/exports/lost_items.csv)");
        System.out.println("2. Export Found Items CSV (data/exports/found_items.csv)");
        System.out.println("3. Import Lost Items CSV");
        System.out.println("4. Import Found Items CSV");
        String opt = readLine("Choice: ");
        try {
            if ("1".equals(opt)) {
                int n = csvHandler.exportLostItems(itemService.getAllLostItems(), "data/exports/lost_items.csv");
                System.out.println("Exported " + n + " lost item(s) to data/exports/lost_items.csv");
            } else if ("2".equals(opt)) {
                int n = csvHandler.exportFoundItems(
                        itemService.getAllFoundItemsAuthorized(admin), "data/exports/found_items.csv");
                System.out.println("Exported " + n + " found item(s) to data/exports/found_items.csv");
            } else if ("3".equals(opt)) {
                String path = readLine("Lost CSV path: ");
                CsvHandler.CsvImportResult<LostItem> res = csvHandler.importLostItems(path);
                int saved = 0;
                for (LostItem item : res.getItems()) {
                    try {
                        itemService.reportLostItem(item);
                        saved++;
                    } catch (Exception ex) {
                        res.getErrors().add(item.getItemName() + ": " + ex.getMessage());
                    }
                }
                System.out.println("Imported " + saved + " lost item(s). Errors: " + res.getErrors().size());
                for (String err : res.getErrors()) {
                    System.out.println("  ERR: " + err);
                }
            } else if ("4".equals(opt)) {
                itemService.requireAdmin(admin);
                String path = readLine("Found CSV path: ");
                CsvHandler.CsvImportResult<FoundItem> res = csvHandler.importFoundItems(path);
                int saved = 0;
                for (FoundItem item : res.getItems()) {
                    try {
                        itemService.reportFoundItem(item);
                        saved++;
                    } catch (Exception ex) {
                        res.getErrors().add(item.getItemName() + ": " + ex.getMessage());
                    }
                }
                System.out.println("Imported " + saved + " found item(s). Errors: " + res.getErrors().size());
                for (String err : res.getErrors()) {
                    System.out.println("  ERR: " + err);
                }
            } else {
                System.out.println("Cancelled.");
            }
        } catch (Exception e) {
            System.out.println("CSV operation error: " + e.getMessage());
        }
    }

    private void handleNotifications() {
        User current = requireLoggedIn();
        if (current == null) {
            return;
        }
        List<Notification> list = claimService.getUserNotifications(current.getUserId());
        System.out.println("\n--- Notifications (" + list.size() + ") ---");
        if (list.isEmpty()) {
            System.out.println("No notifications.");
            return;
        }
        for (Notification n : list) {
            System.out.println("  #" + n.getNotificationId() + " " + n.generateSummary());
        }
        String ans = readLine("Mark all as read? (y/n): ");
        if (ans.equalsIgnoreCase("y") || ans.equalsIgnoreCase("yes")) {
            try {
                int marked = claimService.markAllNotificationsAsRead(current.getUserId());
                System.out.println("Marked " + marked + " notification(s) as read.");
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private void handleLogout() {
        User current = authService.getCurrentUser();
        if (current == null) {
            System.out.println("No user is currently logged in.");
            return;
        }
        logEvent("Logged out");
        authService.logout();
        System.out.println("Logged out successfully.");
    }

    private User requireLoggedIn() {
        User current = authService.getCurrentUser();
        if (current == null) {
            System.out.println("Please login first (Option 2) or register (Option 1).");
        }
        return current;
    }

    private String promptCategory() throws InvalidItemException {
        System.out.println("Categories: 1.Wallet  2.ID Card  3.Electronics  4.Books  5.Keys  6.Clothing  7.Accessories  8.Other");
        String input = readLine("Choose number (1-8) or type category name: ");
        try {
            int idx = Integer.parseInt(input);
            if (idx >= 1 && idx <= CATEGORIES.length) {
                return CATEGORIES[idx - 1];
            }
            throw new InvalidItemException("Category number must be between 1 and " + CATEGORIES.length + ".");
        } catch (NumberFormatException ignored) {
            // Treat as custom category name
        }
        return input;
    }

    private LocalDate promptDate(String prompt) throws InvalidItemException {
        String raw = readLine(prompt);
        if (raw.isEmpty()) {
            return LocalDate.now();
        }
        return ValidationUtil.parseDateStrict(raw);
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.hasNextLine() ? scanner.nextLine().trim() : "";
    }

    private int readInt(String prompt) {
        return Integer.parseInt(readLine(prompt));
    }

    private void logEvent(String message) {
        User current = authService.getCurrentUser();
        String actor = current != null ? current.getUniversityId() : "SYSTEM";
        cache.recordActivity(actor + ": " + message);
        reportService.appendAuditLine(actor + ": " + message);
        try {
            activityLogger.log(actor, message);
        } catch (IOException ignored) {
        }
    }

    private String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }
}
