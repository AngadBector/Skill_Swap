package com.skillswap;

import com.skillswap.enums.RequestStatus;
import com.skillswap.enums.SessionStatus;
import com.skillswap.exception.*;
import com.skillswap.model.*;
import com.skillswap.service.SkillSwapManager;
import com.skillswap.threads.NotificationThread;
import com.skillswap.util.*;

import java.io.IOException;
import java.util.*;

/**
 * SkillSwap Application Entry Point & Interactive Console UI.
 * Tagline: Learn by sharing, grow by exchanging.
 */
public class Main {

    private static final SkillSwapManager manager = new SkillSwapManager();
    private static final Scanner scanner = new Scanner(System.in);
    private static NotificationThread notificationThread;

    private static Student currentStudent = null;
    private static Admin currentAdmin = null;

    public static void main(String[] args) {
        printBanner();
        printDatabaseStatus();

        notificationThread = new NotificationThread(manager.getExchangeService(), 15000);
        notificationThread.start();

        boolean running = true;
        try {
            while (running) {
                printMainMenu();
                String choice = scanner.nextLine().trim();
                running = handleMainMenuChoice(choice);
            }
        } finally {
            if (notificationThread != null) {
                notificationThread.shutdown();
            }
            scanner.close();
            System.out.println("\nThank you for using SkillSwap. Learn by sharing, grow by exchanging!\n");
        }
    }

    private static void printBanner() {
        System.out.println("==================================================================");
        System.out.println("        SKILLSWAP : STUDENT SKILL EXCHANGE PLATFORM               ");
        System.out.println("            Learn by sharing, grow by exchanging.                 ");
        System.out.println("            Chitkara University - Core Java Edition               ");
        System.out.println("==================================================================");
    }

    private static void printDatabaseStatus() {
        if (manager.isDatabaseConnected()) {
            System.out.println("[DB CONNECTED] " + manager.getDatabaseStatusMessage());
        } else {
            System.out.println("\n[DB SETUP NOTICE] Running in In-Memory Demo Mode (changes are NOT persisted to MySQL).");
            System.out.println(manager.getDatabaseStatusMessage());
        }
    }

    private static void printMainMenu() {
        System.out.println("\n========== SKILLSWAP ==========");
        if (currentStudent != null) {
            long pendingIn = manager.getExchangeService().getPendingRequestsFor(currentStudent).size();
            System.out.printf("Logged In: %s (ID: %s) | Rating: %.2f/5.0 | Pending Requests: %d\n",
                    currentStudent.getName(), currentStudent.getStudentId(),
                    currentStudent.getAvgRating(), pendingIn);
        } else if (currentAdmin != null) {
            System.out.println("Logged In: " + currentAdmin.getName() + " [ADMIN]");
        } else {
            System.out.println("Status: Guest Mode (Tip: Option 2 to Login | Demo ID: 2510990033 / password123)");
        }
        System.out.println("-------------------------------");
        System.out.println("1.  Register Student (or Manage My Profile)");
        System.out.println("2.  Login / Logout");
        System.out.println("3.  View All Students");
        System.out.println("4.  Explore Available Skills");
        System.out.println("5.  Add or Remove Skills");
        System.out.println("6.  Find Skill Exchange Partners");
        System.out.println("7.  Send Exchange Request");
        System.out.println("8.  Manage Received Requests");
        System.out.println("9.  Manage Exchange Sessions");
        System.out.println("10. Submit Feedback");
        System.out.println("11. View Student Rankings");
        System.out.println("12. Generate Reports");
        System.out.println("13. Exit");
        System.out.print("Enter your choice (1-13): ");
    }

    private static boolean handleMainMenuChoice(String choice) {
        switch (choice) {
            case "1"  -> handleStudentAccountMenu();
            case "2"  -> handleLoginLogoutMenu();
            case "3"  -> viewAllStudentsMenu();
            case "4"  -> exploreSkillsMenu();
            case "5"  -> { if (ensureStudentLoggedIn()) manageMySkillsMenu(); }
            case "6"  -> { if (ensureStudentLoggedIn()) findPartnersMenu(); }
            case "7"  -> { if (ensureStudentLoggedIn()) sendCustomRequestMenu(); }
            case "8"  -> { if (ensureStudentLoggedIn()) manageRequestsMenu(); }
            case "9"  -> { if (ensureStudentLoggedIn()) manageSessionsMenu(); }
            case "10" -> { if (ensureStudentLoggedIn()) feedbackMenu(); }
            case "11" -> viewRankingsMenu();
            case "12" -> generateReportsMenu();
            case "13" -> { return false; }
            default   -> System.out.println("[ERROR] Invalid choice. Please enter a number from 1 to 13.");
        }
        printLastPersistenceErrorIfAny();
        return true;
    }

    private static void printLastPersistenceErrorIfAny() {
        String err = manager.getLastPersistenceError();
        if (err != null && !err.isBlank()) {
            System.out.println("\n[DB PERSISTENCE WARNING] " + err);
        }
    }

    // ── 1. Register Student & Profile Management ─────────────────────────
    private static void handleStudentAccountMenu() {
        if (currentStudent == null) {
            registerNewStudent();
            return;
        }
        boolean back = false;
        while (!back && currentStudent != null) {
            System.out.println("\n--- STUDENT ACCOUNT & PROFILE ---");
            System.out.println("1. View My Profile");
            System.out.println("2. Update My Details");
            System.out.println("3. Delete My Account");
            System.out.println("4. Register Another Student");
            System.out.println("0. Back");
            System.out.print("Choice: ");
            String ch = scanner.nextLine().trim();
            switch (ch) {
                case "1" -> { printStudentProfile(currentStudent); waitForBackKey(); }
                case "2" -> { updateMyProfile(); waitForBackKey(); }
                case "3" -> { deleteMyAccount(); waitForBackKey(); }
                case "4" -> registerNewStudent();
                case "0" -> back = true;
                default  -> { System.out.println("[ERROR] Invalid choice."); waitForBackKey(); }
            }
        }
    }

    private static void registerNewStudent() {
        System.out.println("\n--- REGISTER NEW STUDENT ---");
        try {
            System.out.print("Student ID (press Enter to auto-generate, or 0 to Back): ");
            String sid = scanner.nextLine().trim();
            if (isBackCommand(sid)) {
                return;
            }

            System.out.print("Full Name: ");
            String name = InputValidator.requireNonBlank(scanner.nextLine(), "Name");

            System.out.print("College Email: ");
            String email = InputValidator.validateEmail(scanner.nextLine());

            System.out.print("Password (min 8 chars, letters + numbers): ");
            String password = InputValidator.validatePassword(scanner.nextLine());

            System.out.print("Department (e.g. Computer Science): ");
            String dept = InputValidator.requireNonBlank(scanner.nextLine(), "Department");

            System.out.print("Semester (1-8): ");
            int sem = InputValidator.parseBoundedInt(scanner.nextLine(), "Semester", 1, 8);

            System.out.print("Short Bio: ");
            String bio = scanner.nextLine().trim();

            Student s = manager.register(sid, name, email, password, dept, sem, bio);
            currentStudent = s;
            currentAdmin = null;
            System.out.println("\n[SUCCESS] Registered & logged in!");
            System.out.println("Assigned Student ID : " + s.getStudentId());
            System.out.println("Student Name        : " + s.getName());
            if (!manager.isDatabaseConnected()) {
                System.out.println("[NOTE] Saved in memory only (MySQL is not configured).");
            }
        } catch (DuplicateStudentException | InvalidInputException e) {
            System.out.println("[ERROR] " + e.getMessage());
        }
        waitForBackKey();
    }

    private static void printStudentProfile(Student s) {
        System.out.println("\n--- STUDENT PROFILE ---");
        System.out.println("Student ID  : " + s.getStudentId());
        System.out.println("Name        : " + s.getName() + (s.isTopRated() ? " [TOP RATED MENTOR]" : ""));
        System.out.println("Email       : " + s.getEmail());
        System.out.println("Department  : " + s.getDepartment() + " (Semester " + s.getSemester() + ")");
        System.out.printf("Rating      : %.2f / 5.0 (%d reviews)\n", s.getAvgRating(), s.getReviewCount());
        System.out.println("Bio         : " + s.getDescription());
        System.out.println("Teaches     : " + (s.getTeachSkills().isEmpty() ? "(None)" : s.getTeachSkills()));
        System.out.println("Wants Learn : " + (s.getLearnSkills().isEmpty() ? "(None)" : s.getLearnSkills()));
    }

    private static void updateMyProfile() {
        System.out.println("\n--- UPDATE MY DETAILS (Leave blank to keep existing) ---");
        try {
            System.out.print("New Name [" + currentStudent.getName() + "]: ");
            String name = scanner.nextLine();

            System.out.print("New Email [" + currentStudent.getEmail() + "]: ");
            String email = scanner.nextLine();

            System.out.print("New Department [" + currentStudent.getDepartment() + "]: ");
            String dept = scanner.nextLine();

            System.out.print("New Semester (1-8) [" + currentStudent.getSemester() + "]: ");
            String semStr = scanner.nextLine().trim();
            Integer sem = semStr.isEmpty() ? null : InputValidator.parseBoundedInt(semStr, "Semester", 1, 8);

            System.out.print("New Bio: ");
            String bio = scanner.nextLine();

            manager.updateStudentProfile(currentStudent.getStudentId(), name, email, dept, sem, bio);
            System.out.println("[SUCCESS] Profile updated.");
        } catch (StudentNotFoundException | DuplicateStudentException | InvalidInputException e) {
            System.out.println("[ERROR] " + e.getMessage());
        }
    }

    private static void deleteMyAccount() {
        System.out.print("Are you sure you want to delete your account (" + currentStudent.getStudentId() + ")? (yes/no): ");
        if (!"yes".equalsIgnoreCase(scanner.nextLine().trim())) {
            System.out.println("[INFO] Account deletion cancelled.");
            return;
        }
        try {
            manager.deleteStudentByStudentId(currentStudent.getStudentId());
            System.out.println("[SUCCESS] Account deleted for " + currentStudent.getName());
            currentStudent = null;
        } catch (StudentNotFoundException e) {
            System.out.println("[ERROR] " + e.getMessage());
        }
    }

    // ── 2. Login / Logout ────────────────────────────────────────────────
    private static void handleLoginLogoutMenu() {
        if (currentStudent != null || currentAdmin != null) {
            System.out.println("\n1. Switch User / Login Another Account");
            System.out.println("2. Logout");
            System.out.println("0. Back");
            System.out.print("Choice: ");
            String ch = scanner.nextLine().trim();
            if ("2".equals(ch)) {
                currentStudent = null;
                currentAdmin = null;
                System.out.println("[SUCCESS] Logged out.");
                waitForBackKey();
                return;
            } else if (!"1".equals(ch)) {
                return;
            }
        }
        performLogin(true);
    }

    private static boolean ensureStudentLoggedIn() {
        if (currentStudent != null) {
            return true;
        }
        System.out.println("\n[INFO] Please log in as a student to access this feature.");
        performLogin(false);
        return currentStudent != null;
    }

    private static void performLogin(boolean pauseAfter) {
        System.out.println("\n--- LOGIN (Use Student ID or Email) ---");
        System.out.println("Demo Student -> Student ID: 2510990033 | Password: password123");
        System.out.print("Enter Student ID (or Email, 0 to Back): ");
        String identifier = scanner.nextLine().trim();
        if (isBackCommand(identifier)) {
            return;
        }
        System.out.print("Enter Password: ");
        String password = scanner.nextLine().trim();

        User user = manager.login(identifier, password);
        if (user instanceof Student) {
            currentStudent = (Student) user;
            currentAdmin = null;
            System.out.println("[SUCCESS] Welcome back, " + currentStudent.getName() + "!");
            if (pauseAfter) waitForBackKey();
        } else if (user instanceof Admin) {
            currentAdmin = (Admin) user;
            currentStudent = null;
            System.out.println("[SUCCESS] Admin login successful: " + currentAdmin.getName());
            if (pauseAfter) waitForBackKey();
        } else {
            System.out.println("[ERROR] Invalid Student ID/Email or password.");
            waitForBackKey();
        }
    }

    // ── 3. View All Students ─────────────────────────────────────────────
    private static void viewAllStudentsMenu() {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- VIEW ALL STUDENTS ---");
            System.out.println("1. Registration Order");
            System.out.println("2. Sorted by Student ID");
            System.out.println("3. Search Student by Student ID");
            System.out.println("4. Search Students by Keyword / Dept / Rating");
            System.out.println("5. Find Students Offering a Specific Skill");
            System.out.println("6. View User Role Summaries");
            System.out.println("0. Back");
            System.out.print("Choice: ");

            String ch = scanner.nextLine().trim();
            switch (ch) {
                case "1" -> {
                    printStudentTable("Students (Registration Order)",
                            manager.getStudentService().getStudentsInRegistrationOrder());
                    waitForBackKey();
                }
                case "2" -> {
                    printStudentTable("Students (Sorted by Student ID)",
                            manager.getStudentService().getStudentsSortedById());
                    waitForBackKey();
                }
                case "3" -> {
                    System.out.print("Enter Student ID (0 to Back): ");
                    String sid = scanner.nextLine().trim();
                    if (isBackCommand(sid)) break;
                    try {
                        Student s = manager.getStudentService().findByStudentId(sid);
                        printStudentProfile(s);
                    } catch (StudentNotFoundException e) {
                        System.out.println("[ERROR] " + e.getMessage());
                    }
                    waitForBackKey();
                }
                case "4" -> {
                    System.out.print("Enter keyword (name, ID, or department; 0 to Back): ");
                    String kw = scanner.nextLine().trim();
                    if (isBackCommand(kw)) break;
                    List<Student> found = manager.getStudentService().searchStudents(kw);
                    printStudentTable("Search Results", found);
                    waitForBackKey();
                }
                case "5" -> {
                    System.out.print("Enter Skill Name (e.g. Java; 0 to Back): ");
                    String skillName = scanner.nextLine().trim();
                    if (isBackCommand(skillName)) break;
                    List<Student> teachers = manager.getStudentService().findStudentsOfferingSkill(skillName);
                    printStudentTable("Students Offering '" + skillName + "'", teachers);
                    waitForBackKey();
                }
                case "6" -> {
                    List<User> allUsers = manager.getStudentService().getAllUsersIncludingAdmins();
                    List<String> summaries = GenericUtils.collectUserSummaries(allUsers);
                    System.out.println("\n--- USER ROLE SUMMARIES ---");
                    summaries.forEach(System.out::println);
                    waitForBackKey();
                }
                case "0" -> back = true;
                default  -> { System.out.println("[ERROR] Invalid option."); waitForBackKey(); }
            }
        }
    }

    private static void printStudentTable(String title, List<Student> students) {
        System.out.println("\n--- " + title + " (" + students.size() + ") ---");
        if (students.isEmpty()) {
            System.out.println("  (No student records found)");
            return;
        }
        System.out.printf("%-12s %-18s %-20s %-4s %-7s %-25s\n",
                "Student ID", "Name", "Department", "Sem", "Rating", "Teaches");
        System.out.println("-".repeat(92));
        for (Student s : students) {
            String teaches = s.getTeachSkills().stream()
                    .map(Skill::getSkillName)
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("-");
            System.out.printf("%-12s %-18s %-20s %-4d %-7.2f %-25s\n",
                    s.getStudentId(), truncate(s.getName(), 17), truncate(s.getDepartment(), 19),
                    s.getSemester(), s.getAvgRating(), truncate(teaches, 25));
        }
    }

    // ── 4. Explore Available Skills ──────────────────────────────────────
    private static void exploreSkillsMenu() {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- EXPLORE AVAILABLE SKILLS ---");
            System.out.println("1. View All Skills Alphabetically");
            System.out.println("2. View All Skills in Added Order");
            System.out.println("3. View Skills Categorized by Domain");
            System.out.println("4. Search Skills by Name");
            System.out.println("5. Show Teachers & Popularity for a Skill");
            System.out.println("6. Add New Skill to Catalogue");
            System.out.println("0. Back");
            System.out.print("Choice: ");

            String ch = scanner.nextLine().trim();
            switch (ch) {
                case "1" -> {
                    Set<Skill> sorted = manager.getSkillService().getAllSkillsAlphabetical();
                    System.out.println("\nAlphabetical Skill Catalogue (" + sorted.size() + "):");
                    sorted.forEach(s -> System.out.println("  * [" + s.getId() + "] " + s));
                    waitForBackKey();
                }
                case "2" -> {
                    List<Skill> ordered = manager.getSkillService().getAllSkillsInsertionOrder();
                    System.out.println("\nInsertion-Ordered Skill Catalogue (" + ordered.size() + "):");
                    ordered.forEach(s -> System.out.println("  * [" + s.getId() + "] " + s));
                    waitForBackKey();
                }
                case "3" -> {
                    Map<String, List<Skill>> grouped = manager.getSkillService().categorizeSkills();
                    System.out.println("\n--- SKILLS BY CATEGORY ---");
                    grouped.forEach((cat, list) -> {
                        System.out.println("[" + cat + "]");
                        list.forEach(s -> System.out.println("   - " + s.getSkillName() + " (ID: " + s.getId() + ")"));
                    });
                    waitForBackKey();
                }
                case "4" -> {
                    System.out.print("Enter search keyword (0 to Back): ");
                    String kw = scanner.nextLine().trim();
                    if (isBackCommand(kw)) break;
                    List<Skill> matches = manager.getSkillService().searchSkills(kw);
                    System.out.println("\nMatching Skills (" + matches.size() + "):");
                    matches.forEach(s -> System.out.println("  * [" + s.getId() + "] " + s));
                    waitForBackKey();
                }
                case "5" -> {
                    System.out.print("Enter exact skill name (e.g. Java; 0 to Back): ");
                    String name = scanner.nextLine().trim();
                    if (isBackCommand(name)) break;
                    Optional<Skill> found = manager.getSkillService().findByNameExact(name);
                    if (found.isEmpty()) {
                        System.out.println("[INFO] Skill not found in catalogue: " + name);
                    } else {
                        int freq = manager.getSkillService().countTeachersForSkill(found.get(), manager.getAllStudents());
                        System.out.println("Teachers offering '" + found.get().getSkillName() + "': " + freq);
                        printStudentTable("Mentors for " + found.get().getSkillName(),
                                manager.getStudentService().findStudentsOfferingSkill(found.get().getSkillName()));
                    }
                    waitForBackKey();
                }
                case "6" -> {
                    try {
                        System.out.print("Skill Name (0 to Back): ");
                        String name = scanner.nextLine();
                        if (isBackCommand(name)) break;
                        System.out.print("Category (e.g. Programming, Media, Design): ");
                        String cat = scanner.nextLine();
                        Skill created = manager.addCustomSkill(name, cat);
                        System.out.println("[SUCCESS] Catalogue contains: [" + created.getId() + "] " + created);
                    } catch (InvalidSkillException e) {
                        System.out.println("[ERROR] " + e.getMessage());
                    }
                    waitForBackKey();
                }
                case "0" -> back = true;
                default  -> { System.out.println("[ERROR] Invalid option."); waitForBackKey(); }
            }
        }
    }

    // ── 5. Add or Remove My Skills ───────────────────────────────────────
    private static void manageMySkillsMenu() {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- MANAGE MY SKILLS (" + currentStudent.getName() + ") ---");
            System.out.println("TEACH List:");
            if (currentStudent.getTeachSkills().isEmpty()) System.out.println("  (None)");
            else currentStudent.getTeachSkills().forEach(s -> System.out.println("  * [" + s.getId() + "] " + s));

            System.out.println("LEARN List:");
            if (currentStudent.getLearnSkills().isEmpty()) System.out.println("  (None)");
            else currentStudent.getLearnSkills().forEach(s -> System.out.println("  * [" + s.getId() + "] " + s));

            System.out.println("\n1. Add Skill from Catalogue");
            System.out.println("2. Add Custom Skill");
            System.out.println("3. Remove Skill from My Profile");
            System.out.println("0. Back");
            System.out.print("Choice: ");
            String ch = scanner.nextLine().trim();

            switch (ch) {
                case "1" -> {
                    List<Skill> catalogue = manager.getSkillCatalogue();
                    for (int i = 0; i < catalogue.size(); i++) {
                        System.out.printf("%2d. %-22s [%s]\n", i + 1, catalogue.get(i).getSkillName(), catalogue.get(i).getCategory());
                    }
                    try {
                        System.out.print("Enter number (0 to Back): ");
                        int idx = InputValidator.parseBoundedInt(scanner.nextLine(), "Skill selection", 0, catalogue.size());
                        if (idx == 0) break;
                        Skill selected = catalogue.get(idx - 1);
                        System.out.print("Add as (1) TEACH, (2) LEARN, or (0) Back: ");
                        String type = scanner.nextLine().trim();
                        if (isBackCommand(type)) break;
                        if ("1".equals(type)) {
                            manager.addTeachSkill(currentStudent, selected);
                            System.out.println("[SUCCESS] Added '" + selected.getSkillName() + "' to TEACH.");
                        } else if ("2".equals(type)) {
                            manager.addLearnSkill(currentStudent, selected);
                            System.out.println("[SUCCESS] Added '" + selected.getSkillName() + "' to LEARN.");
                        } else {
                            System.out.println("[ERROR] Invalid selection.");
                        }
                    } catch (InvalidSkillException | InvalidInputException e) {
                        System.out.println("[ERROR] " + e.getMessage());
                    }
                    waitForBackKey();
                }
                case "2" -> {
                    try {
                        System.out.print("Custom Skill Name (0 to Back): ");
                        String name = scanner.nextLine();
                        if (isBackCommand(name)) break;
                        System.out.print("Category: ");
                        String cat = scanner.nextLine();
                        Skill sk = manager.addCustomSkill(name, cat);
                        System.out.print("Add as (1) TEACH, (2) LEARN, or (0) Back: ");
                        String type = scanner.nextLine().trim();
                        if (isBackCommand(type)) break;
                        if ("1".equals(type)) {
                            manager.addTeachSkill(currentStudent, sk);
                            System.out.println("[SUCCESS] Added '" + sk.getSkillName() + "' to TEACH.");
                        } else if ("2".equals(type)) {
                            manager.addLearnSkill(currentStudent, sk);
                            System.out.println("[SUCCESS] Added '" + sk.getSkillName() + "' to LEARN.");
                        } else {
                            System.out.println("[ERROR] Invalid selection.");
                        }
                    } catch (InvalidSkillException e) {
                        System.out.println("[ERROR] " + e.getMessage());
                    }
                    waitForBackKey();
                }
                case "3" -> {
                    try {
                        System.out.print("Enter Skill ID to remove (0 to Back): ");
                        String rawSid = scanner.nextLine().trim();
                        if (isBackCommand(rawSid)) break;
                        long sid = InputValidator.parsePositiveLong(rawSid, "Skill ID");
                        System.out.print("Remove from (1) TEACH, (2) LEARN, or (0) Back: ");
                        String type = scanner.nextLine().trim();
                        if (isBackCommand(type)) break;
                        if ("1".equals(type)) {
                            manager.removeTeachSkill(currentStudent, sid);
                            System.out.println("[SUCCESS] Removed from TEACH list.");
                        } else if ("2".equals(type)) {
                            manager.removeLearnSkill(currentStudent, sid);
                            System.out.println("[SUCCESS] Removed from LEARN list.");
                        } else {
                            System.out.println("[ERROR] Invalid selection.");
                        }
                    } catch (InvalidInputException e) {
                        System.out.println("[ERROR] " + e.getMessage());
                    }
                    waitForBackKey();
                }
                case "0" -> back = true;
                default  -> { System.out.println("[ERROR] Invalid choice."); waitForBackKey(); }
            }
        }
    }

    // ── 6. Find Skill Exchange Partners ──────────────────────────────────
    private static void findPartnersMenu() {
        System.out.println("\n==================================================================");
        System.out.println("                 SKILL MATCHING RECOMMENDATIONS                   ");
        System.out.println("==================================================================");

        if (currentStudent.getTeachSkills().isEmpty()) {
            System.out.println("[INFO] Please add at least one TEACH skill (Option 5) first.");
            waitForBackKey();
            return;
        }

        List<MatchResult> matches = manager.findMatches(currentStudent);
        boolean sentOrError = false;
        if (matches.isEmpty()) {
            System.out.println("[INFO] No compatible partners found yet. Add more TEACH/LEARN skills.");
        } else {
            for (int i = 0; i < matches.size(); i++) {
                MatchResult m = matches.get(i);
                System.out.printf("[%d] [%s | Score: %d%%]\n", i + 1, m.getMatchType(), m.getCompatibilityScore());
                System.out.printf("    Partner        : %s (ID: %s | %s, Sem %d | Rating: %.2f/5.0)\n",
                        m.getPartner().getName(), m.getPartner().getStudentId(),
                        m.getPartner().getDepartment(), m.getPartner().getSemester(), m.getPartner().getAvgRating());
                System.out.printf("    You Teach      : %s\n", m.getOfferedSkill().getSkillName());
                System.out.printf("    Partner Teaches: %s\n", m.getRequestedSkill().getSkillName());
                System.out.printf("    Detail         : %s\n", m.getDetail());
                System.out.println("------------------------------------------------------------------");
            }

            List<Student> peers = manager.getStudentService().findStudentsWithCommonInterests(currentStudent);
            if (!peers.isEmpty()) {
                System.out.println("\nPeers Sharing Common Learning Interests:");
                peers.forEach(p -> System.out.println("  * " + p.getName() + " (" + p.getStudentId() + ") -> Wants: " + p.getLearnSkills()));
            }

            System.out.print("\nEnter match number [1-" + matches.size() + "] to send request (0 to Back): ");
            try {
                int sel = InputValidator.parseBoundedInt(scanner.nextLine(), "Match number", 0, matches.size());
                if (sel == 0) {
                    return;
                }
                MatchResult chosen = matches.get(sel - 1);
                String msg = "Hi " + chosen.getPartner().getName() + ", let's exchange "
                        + chosen.getOfferedSkill().getSkillName() + " for "
                        + chosen.getRequestedSkill().getSkillName() + "!";
                ExchangeRequest req = manager.sendRequest(
                        currentStudent, chosen.getPartner(),
                        chosen.getOfferedSkill(), chosen.getRequestedSkill(), msg);
                System.out.println("[SUCCESS] Sent Request #" + req.getId() + " to " + chosen.getPartner().getName());
                sentOrError = true;
            } catch (InvalidRequestException | ExchangeNotAllowedException | InvalidInputException e) {
                System.out.println("[ERROR] " + e.getMessage());
                sentOrError = true;
            }
        }

        if (matches.isEmpty() || sentOrError) {
            waitForBackKey();
        }
    }

    // ── 7. Send Exchange Request (Custom / Direct) ───────────────────────
    private static void sendCustomRequestMenu() {
        System.out.println("\n--- SEND EXCHANGE REQUEST ---");
        if (currentStudent.getTeachSkills().isEmpty()) {
            System.out.println("[INFO] Add at least one skill you can TEACH first (Option 5).");
            waitForBackKey();
            return;
        }
        try {
            System.out.print("Enter Partner Student ID (0 to Back): ");
            String pid = scanner.nextLine().trim();
            if (isBackCommand(pid)) {
                return;
            }
            Student partner = manager.getStudentService().findByStudentId(pid);

            System.out.println("Your TEACH skills:");
            currentStudent.getTeachSkills().forEach(s -> System.out.println("  [" + s.getId() + "] " + s.getSkillName()));
            System.out.print("Enter Skill Name you offer (0 to Back): ");
            String offInput = scanner.nextLine().trim();
            if (isBackCommand(offInput)) return;
            String offName = InputValidator.requireNonBlank(offInput, "Offered skill");
            Skill offered = manager.getSkillService().findByNameExact(offName)
                    .orElseThrow(() -> new InvalidSkillException("Unknown skill: " + offName));

            System.out.println("Partner TEACH skills:");
            partner.getTeachSkills().forEach(s -> System.out.println("  [" + s.getId() + "] " + s.getSkillName()));
            System.out.print("Enter Skill Name you want to learn from partner (0 to Back): ");
            String reqInput = scanner.nextLine().trim();
            if (isBackCommand(reqInput)) return;
            String reqName = InputValidator.requireNonBlank(reqInput, "Requested skill");
            Skill requested = manager.getSkillService().findByNameExact(reqName)
                    .orElseThrow(() -> new InvalidSkillException("Unknown skill: " + reqName));

            System.out.print("Personal Message: ");
            String msg = scanner.nextLine().trim();

            ExchangeRequest req = manager.sendRequest(currentStudent, partner, offered, requested, msg);
            System.out.println("[SUCCESS] Request #" + req.getId() + " sent (" + req.getStatus() + ").");
        } catch (StudentNotFoundException | InvalidSkillException | InvalidRequestException
                 | ExchangeNotAllowedException | InvalidInputException e) {
            System.out.println("[ERROR] " + e.getMessage());
        }
        waitForBackKey();
    }

    // ── 8. Manage Received & Sent Requests ───────────────────────────────
    private static void manageRequestsMenu() {
        boolean back = false;
        while (!back) {
            List<ExchangeRequest> incoming = manager.getExchangeService().getPendingRequestsFor(currentStudent);
            System.out.println("\n--- MANAGE EXCHANGE REQUESTS ---");
            System.out.println("Incoming PENDING Requests (" + incoming.size() + "):");
            if (incoming.isEmpty()) {
                System.out.println("  (None pending)");
            } else {
                for (int i = 0; i < incoming.size(); i++) {
                    ExchangeRequest r = incoming.get(i);
                    System.out.printf("  [%d] Req#%d from %s (%s) | Offers: %s | Wants: %s | Priority: %d\n",
                            i + 1, r.getId(), r.getSender().getName(), r.getSender().getStudentId(),
                            r.getOfferedSkill().getSkillName(), r.getRequestedSkill().getSkillName(),
                            r.getPriorityLevel());
                    if (r.getMessage() != null && !r.getMessage().isBlank()) {
                        System.out.println("      Message: \"" + r.getMessage() + "\"");
                    }
                }
            }

            System.out.println("\nActions:");
            System.out.println("  [Number]  Accept incoming request (creates Exchange Session)");
            System.out.println(" -[Number]  Reject incoming request");
            System.out.println("  C         Cancel one of your PENDING sent requests");
            System.out.println("  S         View Sent Requests");
            System.out.println("  H         View Full Request History");
            System.out.println("  P         View Priority Request Queue");
            System.out.println("  0         Back");
            System.out.print("Choice: ");

            String input = scanner.nextLine().trim();
            if ("0".equals(input)) {
                back = true;
            } else if ("C".equalsIgnoreCase(input)) {
                cancelSentRequestFlow();
            } else if ("S".equalsIgnoreCase(input)) {
                List<ExchangeRequest> sent = manager.getSentRequests(currentStudent);
                System.out.println("\nSent Requests (" + sent.size() + "):");
                sent.forEach(r -> System.out.println("  * " + r));
                waitForBackKey();
            } else if ("H".equalsIgnoreCase(input)) {
                System.out.println("\nExchange History (Newest First):");
                manager.getExchangeService().getHistoryNewestFirst().forEach(r -> System.out.println("  * " + r));
                waitForBackKey();
            } else if ("P".equalsIgnoreCase(input)) {
                System.out.println("\nPending Requests by Priority:");
                manager.getExchangeService().getPriorityOrderedPendingRequests()
                        .forEach(r -> System.out.println("  * " + r));
                System.out.println("\nActive Request Queue Order:");
                manager.getExchangeService().getDequeSnapshot()
                        .forEach(r -> System.out.println("  * " + r));
                waitForBackKey();
            } else {
                try {
                    int val = Integer.parseInt(input);
                    if (val > 0 && val <= incoming.size()) {
                        ExchangeRequest target = incoming.get(val - 1);
                        ExchangeSession session = manager.acceptRequest(target.getId(), currentStudent);
                        System.out.println("[SUCCESS] Accepted Request #" + target.getId()
                                + " & scheduled Session #" + session.getId());
                    } else if (val < 0 && Math.abs(val) <= incoming.size()) {
                        ExchangeRequest target = incoming.get(Math.abs(val) - 1);
                        manager.rejectRequest(target.getId(), currentStudent);
                        System.out.println("[SUCCESS] Rejected Request #" + target.getId());
                    } else {
                        System.out.println("[ERROR] Invalid request serial number.");
                    }
                } catch (NumberFormatException e) {
                    System.out.println("[ERROR] Unrecognized input.");
                } catch (InvalidRequestException e) {
                    System.out.println("[ERROR] " + e.getMessage());
                }
                waitForBackKey();
            }
        }
    }

    private static void cancelSentRequestFlow() {
        List<ExchangeRequest> sentPending = manager.getSentRequests(currentStudent).stream()
                .filter(r -> r.getStatus() == RequestStatus.PENDING)
                .toList();
        if (sentPending.isEmpty()) {
            System.out.println("[INFO] You have no PENDING sent requests to cancel.");
            waitForBackKey();
            return;
        }
        System.out.println("\nYour Pending Sent Requests:");
        sentPending.forEach(r -> System.out.println("  * " + r));
        try {
            System.out.print("Enter Request ID to cancel (0 to Back): ");
            String rawId = scanner.nextLine().trim();
            if (isBackCommand(rawId)) return;
            long reqId = InputValidator.parsePositiveLong(rawId, "Request ID");
            manager.cancelRequest(reqId, currentStudent);
            System.out.println("[SUCCESS] Request #" + reqId + " marked CANCELLED.");
        } catch (InvalidRequestException | InvalidInputException e) {
            System.out.println("[ERROR] " + e.getMessage());
        }
        waitForBackKey();
    }

    // ── 9. Manage Exchange Sessions ──────────────────────────────────────
    private static void manageSessionsMenu() {
        boolean back = false;
        while (!back) {
            List<ExchangeSession> mySessions = manager.getExchangeService().getSessionsForStudent(currentStudent);
            System.out.println("\n--- MANAGE EXCHANGE SESSIONS (" + currentStudent.getName() + ") ---");
            if (mySessions.isEmpty()) {
                System.out.println("  (No exchange sessions yet. Accept a request in Option 8 to create one.)");
            } else {
                mySessions.forEach(s -> System.out.println("  * " + s));
            }

            System.out.println("\n1. Create / Schedule Session for Accepted Request");
            System.out.println("2. Update Session Details (Topic / Time / Duration / Mode)");
            System.out.println("3. Update Session Status (IN_PROGRESS / COMPLETED / CANCELLED)");
            System.out.println("0. Back");
            System.out.print("Choice: ");
            String ch = scanner.nextLine().trim();

            switch (ch) {
                case "1" -> createSessionFlow();
                case "2" -> updateSessionDetailsFlow();
                case "3" -> updateSessionStatusFlow();
                case "0" -> back = true;
                default  -> { System.out.println("[ERROR] Invalid choice."); waitForBackKey(); }
            }
        }
    }

    private static void createSessionFlow() {
        List<ExchangeRequest> accepted = manager.getAllRequests().stream()
                .filter(r -> r.getStatus() == RequestStatus.ACCEPTED
                        && (r.getSender().getId() == currentStudent.getId()
                        || r.getReceiver().getId() == currentStudent.getId()))
                .toList();
        if (accepted.isEmpty()) {
            System.out.println("[INFO] No ACCEPTED requests found.");
            waitForBackKey();
            return;
        }
        System.out.println("Accepted Requests:");
        accepted.forEach(r -> System.out.println("  * " + r));
        try {
            System.out.print("Enter Request ID (0 to Back): ");
            String rawId = scanner.nextLine().trim();
            if (isBackCommand(rawId)) return;
            long reqId = InputValidator.parsePositiveLong(rawId, "Request ID");
            ExchangeRequest req = manager.getExchangeService().findRequestById(reqId);
            if (req == null) throw new InvalidRequestException("Request not found.");

            System.out.print("Session Topic: ");
            String topic = InputValidator.requireNonBlank(scanner.nextLine(), "Topic");
            System.out.print("Scheduled Time (e.g. Sunday 5:00 PM): ");
            String time = InputValidator.requireNonBlank(scanner.nextLine(), "Scheduled Time");
            System.out.print("Duration in minutes (15-240): ");
            int mins = InputValidator.parseBoundedInt(scanner.nextLine(), "Duration", 15, 240);
            System.out.print("Meeting Mode (Online / Campus Library): ");
            String mode = InputValidator.requireNonBlank(scanner.nextLine(), "Meeting Mode");
            System.out.print("Notes: ");
            String notes = scanner.nextLine().trim();

            ExchangeSession session = manager.getExchangeService()
                    .createSessionForAcceptedRequest(req, topic, time, mins, mode, notes);
            System.out.println("[SUCCESS] Session #" + session.getId() + " saved: " + session);
        } catch (InvalidRequestException | InvalidInputException e) {
            System.out.println("[ERROR] " + e.getMessage());
        }
        waitForBackKey();
    }

    private static void updateSessionDetailsFlow() {
        try {
            System.out.print("Enter Session ID (0 to Back): ");
            String rawSid = scanner.nextLine().trim();
            if (isBackCommand(rawSid)) return;
            long sid = InputValidator.parsePositiveLong(rawSid, "Session ID");
            System.out.print("New Topic (blank to keep): ");
            String topic = scanner.nextLine();
            System.out.print("New Scheduled Time (blank to keep): ");
            String time = scanner.nextLine();
            System.out.print("New Duration mins (blank to keep): ");
            String durRaw = scanner.nextLine().trim();
            int dur = durRaw.isEmpty() ? 0 : InputValidator.parseBoundedInt(durRaw, "Duration", 15, 240);
            System.out.print("New Meeting Mode (blank to keep): ");
            String mode = scanner.nextLine();
            System.out.print("New Notes (blank to keep): ");
            String notes = scanner.nextLine();

            ExchangeSession updated = manager.updateSessionDetails(sid, currentStudent, topic, time, dur, mode, notes);
            System.out.println("[SUCCESS] Updated: " + updated);
        } catch (InvalidRequestException | InvalidInputException e) {
            System.out.println("[ERROR] " + e.getMessage());
        }
        waitForBackKey();
    }

    private static void updateSessionStatusFlow() {
        try {
            System.out.print("Enter Session ID (0 to Back): ");
            String rawSid = scanner.nextLine().trim();
            if (isBackCommand(rawSid)) return;
            long sid = InputValidator.parsePositiveLong(rawSid, "Session ID");
            System.out.println("Select Status: 1=IN_PROGRESS, 2=COMPLETED, 3=CANCELLED, 0=Back");
            System.out.print("Choice: ");
            String stChoice = scanner.nextLine().trim();
            if (isBackCommand(stChoice)) return;
            SessionStatus newStatus = switch (stChoice) {
                case "1" -> SessionStatus.IN_PROGRESS;
                case "2" -> SessionStatus.COMPLETED;
                case "3" -> SessionStatus.CANCELLED;
                default  -> throw new InvalidInputException("Invalid status selection.");
            };
            System.out.print("Session Notes / Summary: ");
            String notes = scanner.nextLine();

            ExchangeSession updated = manager.updateSessionStatus(sid, currentStudent, newStatus, notes);
            System.out.println("[SUCCESS] Session #" + updated.getId() + " is now " + updated.getStatus());
            if (newStatus == SessionStatus.COMPLETED) {
                System.out.println("[INFO] Linked exchange request marked COMPLETED. You can submit feedback in Option 10!");
            }
        } catch (InvalidRequestException | InvalidInputException e) {
            System.out.println("[ERROR] " + e.getMessage());
        }
        waitForBackKey();
    }

    // ── 10. Feedback System ──────────────────────────────────────────────
    private static void feedbackMenu() {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- FEEDBACK & RATINGS ---");
            System.out.println("1. Submit Feedback for Completed Exchange");
            System.out.println("2. View Feedback Received by Me");
            System.out.println("3. View All Platform Feedback History");
            System.out.println("0. Back");
            System.out.print("Choice: ");

            String ch = scanner.nextLine().trim();
            switch (ch) {
                case "1" -> {
                    List<ExchangeRequest> completed = manager.getCompletedRequestsFor(currentStudent);
                    if (completed.isEmpty()) {
                        System.out.println("[INFO] No COMPLETED exchanges available to rate.");
                        waitForBackKey();
                        break;
                    }
                    completed.forEach(r -> {
                        boolean rated = manager.hasReviewed(r.getId(), currentStudent);
                        System.out.println("  * " + r + (rated ? " [ALREADY RATED]" : ""));
                    });
                    try {
                        System.out.print("Enter Exchange Request ID (0 to Back): ");
                        String rawId = scanner.nextLine().trim();
                        if (isBackCommand(rawId)) break;
                        long reqId = InputValidator.parsePositiveLong(rawId, "Exchange Request ID");
                        System.out.print("Teaching Rating (1-5): ");
                        int teach = InputValidator.parseBoundedInt(scanner.nextLine(), "Teaching rating", 1, 5);
                        System.out.print("Overall Rating (1-5): ");
                        int overall = InputValidator.parseBoundedInt(scanner.nextLine(), "Overall rating", 1, 5);
                        System.out.print("Comment: ");
                        String comment = scanner.nextLine().trim();

                        Feedback fb = manager.submitFeedback(reqId, currentStudent, teach, overall, comment);
                        System.out.printf("[SUCCESS] Feedback #%d submitted! Partner new rating: %.2f/5.0\n",
                                fb.getId(), fb.getReviewedStudent().getAvgRating());
                    } catch (InvalidRequestException | ExchangeNotAllowedException | InvalidInputException e) {
                        System.out.println("[ERROR] " + e.getMessage());
                    }
                    waitForBackKey();
                }
                case "2" -> {
                    List<Feedback> mine = manager.getReviewsFor(currentStudent);
                    System.out.printf("\nFeedback for %s (Avg %.2f/5.0):\n",
                            currentStudent.getName(), currentStudent.getAvgRating());
                    if (mine.isEmpty()) System.out.println("  (No feedback yet)");
                    else mine.forEach(f -> System.out.println("  * " + f));
                    waitForBackKey();
                }
                case "3" -> {
                    List<Feedback> all = manager.getFeedbackService().getAllFeedback();
                    System.out.println("\nAll Platform Feedback (" + all.size() + "):");
                    all.forEach(f -> System.out.println("  * " + f));
                    waitForBackKey();
                }
                case "0" -> back = true;
                default  -> { System.out.println("[ERROR] Invalid choice."); waitForBackKey(); }
            }
        }
    }

    // ── 11. View Student Rankings ────────────────────────────────────────
    private static void viewRankingsMenu() {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- STUDENT RANKINGS & SORTING ---");
            System.out.println("1. Top Rated First");
            System.out.println("2. Lowest Rated First");
            System.out.println("3. Alphabetical by Name");
            System.out.println("4. Filter by Minimum Rating");
            System.out.println("5. Top 3 Mentors & Highest/Lowest Summary");
            System.out.println("0. Back");
            System.out.print("Choice: ");

            String ch = scanner.nextLine().trim();
            switch (ch) {
                case "1" -> {
                    printStudentTable("Rankings (Highest Rating First)",
                            manager.getStudentService().getRankingsByRatingDesc());
                    waitForBackKey();
                }
                case "2" -> {
                    printStudentTable("Rankings (Lowest Rating First)",
                            manager.getStudentService().getRankingsByRatingAsc());
                    waitForBackKey();
                }
                case "3" -> {
                    printStudentTable("Students (Alphabetical by Name)",
                            manager.getStudentService().getStudentsSortedByName());
                    waitForBackKey();
                }
                case "4" -> {
                    try {
                        System.out.print("Minimum Rating (0.0 - 5.0; or B to Back): ");
                        String raw = scanner.nextLine().trim();
                        if ("b".equalsIgnoreCase(raw) || "back".equalsIgnoreCase(raw)) break;
                        double min = InputValidator.parseRatingThreshold(raw);
                        printStudentTable("Students with Rating >= " + min,
                                manager.getStudentService().searchStudents(min));
                    } catch (InvalidInputException e) {
                        System.out.println("[ERROR] " + e.getMessage());
                    }
                    waitForBackKey();
                }
                case "5" -> {
                    printStudentTable("Top 3 Mentors",
                            manager.getStudentService().getTopRatedPage(0, 3));
                    manager.getStudentService().getHighestRatedStudent().ifPresent(max ->
                            System.out.println("Highest Rated: " + max.getName() + " (" + max.getAvgRating() + ")"));
                    manager.getStudentService().getLowestRatedStudent().ifPresent(min ->
                            System.out.println("Lowest Rated : " + min.getName() + " (" + min.getAvgRating() + ")"));
                    waitForBackKey();
                }
                case "0" -> back = true;
                default  -> { System.out.println("[ERROR] Invalid choice."); waitForBackKey(); }
            }
        }
    }

    // ── 12. Generate Reports ─────────────────────────────────────────────
    private static void generateReportsMenu() {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- REPORTS & ANALYTICS ---");
            System.out.println("1. Full Platform Analytics Report");
            System.out.println("2. Student Compatibility & Skill-Rating Matrices");
            System.out.println("3. Exchange Audit Log");
            System.out.println("4. Save Full Report to reports/skillswap_report.txt");
            System.out.println("0. Back");
            System.out.print("Choice: ");

            String ch = scanner.nextLine().trim();
            switch (ch) {
                case "1" -> {
                    System.out.println(ReportGenerator.generateFullPlatformReport(manager));
                    waitForBackKey();
                }
                case "2" -> {
                    System.out.println(ReportGenerator.generateMatrixReport(manager));
                    waitForBackKey();
                }
                case "3" -> {
                    System.out.println(ReportGenerator.buildThreadSafeAuditLog(manager.getAllRequests()));
                    waitForBackKey();
                }
                case "4" -> {
                    String full = ReportGenerator.generateFullPlatformReport(manager)
                            + "\n" + ReportGenerator.generateMatrixReport(manager);
                    try {
                        String path = "reports/skillswap_report.txt";
                        FileManager.saveReportToFile(full, path);
                        System.out.println("[SUCCESS] Report saved to " + path);
                    } catch (IOException e) {
                        System.out.println("[ERROR] Failed to save report: " + e.getMessage());
                    }
                    waitForBackKey();
                }
                case "0" -> back = true;
                default  -> { System.out.println("[ERROR] Invalid choice."); waitForBackKey(); }
            }
        }
    }

    private static boolean isBackCommand(String input) {
        if (input == null) return false;
        String clean = input.trim();
        return "0".equals(clean) || "b".equalsIgnoreCase(clean) || "back".equalsIgnoreCase(clean);
    }

    private static void waitForBackKey() {
        System.out.print("\nPress 0 or Enter to go Back: ");
        scanner.nextLine();
    }

    private static String truncate(String s, int maxLen) {
        if (s == null) return "";
        return s.length() <= maxLen ? s : s.substring(0, maxLen - 3) + "...";
    }
}
