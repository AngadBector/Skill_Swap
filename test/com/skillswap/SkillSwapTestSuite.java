package com.skillswap;

import com.skillswap.database.DBConnection;
import com.skillswap.enums.RequestStatus;
import com.skillswap.enums.SessionStatus;
import com.skillswap.exception.*;
import com.skillswap.model.*;
import com.skillswap.service.*;
import com.skillswap.threads.*;
import com.skillswap.util.*;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.*;

/**
 * Automated Verification Suite for SkillSwap covering all functional requirements,
 * edge cases, exceptions, collections, concurrency, file I/O, generics, streams, and JDBC error handling.
 */
public class SkillSwapTestSuite {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=== Running SkillSwap Automated Verification Suite ===");

        runTest("1. Student Registration, Auto-ID, Update, Delete & Polymorphism", SkillSwapTestSuite::testStudentManagementAndPolymorphism);
        runTest("2. Duplicate Registration, Invalid Login & Missing Student", SkillSwapTestSuite::testAuthAndStudentExceptions);
        runTest("3. Skill Management, Validation, Collections & Popularity", SkillSwapTestSuite::testSkillManagementAndCollections);
        runTest("4. Matching Engine, Self-Exchange & Incompatible Validation", SkillSwapTestSuite::testMatchingAndIncompatibility);
        runTest("5. Request Lifecycle, Queues, ListIterator & Exchange Sessions", SkillSwapTestSuite::testRequestsAndSessions);
        runTest("6. Feedback Rules, Rating Recalculation & Edge Cases", SkillSwapTestSuite::testFeedbackAndRatings);
        runTest("7. Rankings, Comparators, Collections min/max/reverse & Streams", SkillSwapTestSuite::testRankingsAndStreams);
        runTest("8. Multidimensional Arrays, Strings & Generic Utilities", SkillSwapTestSuite::testMatricesStringsAndGenerics);
        runTest("9. File Handling (CSV Export/Import, Byte Streams, StreamTokenizer, FileNotFound)", SkillSwapTestSuite::testFileHandling);
        runTest("10. Concurrency (Producer-Consumer, Daemon Thread, Join & Synchronized Lock)", SkillSwapTestSuite::testMultithreading);
        runTest("11. JDBC Configuration & Connection Failure Diagnostics", SkillSwapTestSuite::testDatabaseErrorHandling);
        runTest("12. Empty Collections & Boundary Behavior", SkillSwapTestSuite::testEmptyCollections);
        runTest("13. Login Password Normalization, Email & Password Rules", SkillSwapTestSuite::testCredentialValidation);

        System.out.println("\n=======================================================");
        System.out.printf("TEST SUMMARY: %d PASSED, %d FAILED%n", passed, failed);
        System.out.println("=======================================================");
        if (failed > 0) {
            System.exit(1);
        }
    }

    @FunctionalInterface
    interface TestCase {
        void execute() throws Exception;
    }

    private static void runTest(String name, TestCase tc) {
        try {
            tc.execute();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("[FAIL] " + name + " -> " + t.getClass().getSimpleName() + ": " + t.getMessage());
            t.printStackTrace(System.out);
        }
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static void assertEquals(Object expected, Object actual, String msg) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(msg + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    private static void testStudentManagementAndPolymorphism() throws Exception {
        SkillSwapManager manager = new SkillSwapManager(false);
        Student s = manager.register("", "Riya Kapoor", "riya@chitkara.edu", "secret123", "CSE", 4, "Java learner");
        assertTrue(s.getStudentId() != null && !s.getStudentId().isBlank(), "Auto-generated Student ID missing");

        // Login with Student ID
        User logged = manager.login(s.getStudentId(), "secret123");
        assertTrue(logged instanceof Student, "Should login by generated Student ID");
        assertEquals("STUDENT", logged.getRole(), "Runtime polymorphism getRole()");

        // Polymorphism with Admin
        User admin = manager.login("admin@skillswap.edu", "admin123");
        assertTrue(admin instanceof Admin, "Admin login should return Admin");
        assertEquals("ADMIN", admin.getRole(), "Admin role check");

        // Update profile
        manager.updateStudentProfile(s.getStudentId(), "Riya K.", null, "Software Eng", 5, "Updated bio");
        Student fetched = manager.getStudentService().findByStudentId(s.getStudentId());
        assertEquals("Riya K.", fetched.getName(), "Updated name");
        assertEquals(5, fetched.getSemester(), "Updated semester");

        // Collections checks: LinkedHashMap & TreeMap
        assertTrue(manager.getStudentService().getStudentsInRegistrationOrder().size() >= 10, "LinkedHashMap count");
        List<Student> treeSorted = manager.getStudentService().getStudentsSortedById();
        assertTrue(treeSorted.get(0).getStudentId().compareToIgnoreCase(treeSorted.get(1).getStudentId()) <= 0,
                "TreeMap must return sorted Student IDs");

        // Delete account
        manager.deleteStudentByStudentId(s.getStudentId());
        boolean notFoundThrown = false;
        try {
            manager.getStudentService().findByStudentId(s.getStudentId());
        } catch (StudentNotFoundException e) {
            notFoundThrown = true;
        }
        assertTrue(notFoundThrown, "Deleted student should throw StudentNotFoundException");
    }

    private static void testAuthAndStudentExceptions() throws Exception {
        SkillSwapManager manager = new SkillSwapManager(false);

        // Duplicate email / ID
        boolean dupThrown = false;
        try {
            manager.register("2510990033", "Clone", "clone@chitkara.edu", "password123", "CSE", 2, "");
        } catch (DuplicateStudentException e) {
            dupThrown = true;
        }
        assertTrue(dupThrown, "Duplicate Student ID should throw DuplicateStudentException");

        // Invalid login
        assertTrue(manager.login("2510990033", "wrongpass") == null, "Wrong password must return null");
        assertTrue(manager.login("nonexistent", "password123") == null, "Unknown user must return null");

        // Invalid input (unchecked InvalidInputException)
        boolean invalidInputThrown = false;
        try {
            InputValidator.parseBoundedInt("12", "Semester", 1, 8);
        } catch (InvalidInputException e) {
            invalidInputThrown = true;
        }
        assertTrue(invalidInputThrown, "Semester > 8 must throw InvalidInputException");
    }

    private static void testSkillManagementAndCollections() throws Exception {
        SkillSwapManager manager = new SkillSwapManager(false);
        SkillService skillService = manager.getSkillService();

        // Invalid skill name
        boolean emptySkillThrown = false;
        try {
            skillService.addSkill("   ", "Tech");
        } catch (InvalidSkillException e) {
            emptySkillThrown = true;
        }
        assertTrue(emptySkillThrown, "Blank skill name must throw InvalidSkillException");

        // Duplicate skill
        boolean dupSkillThrown = false;
        try {
            skillService.addSkill("java", "Programming");
        } catch (InvalidSkillException e) {
            dupSkillThrown = true;
        }
        assertTrue(dupSkillThrown, "Duplicate skill must throw InvalidSkillException");

        // TreeSet alphabetical order
        Set<Skill> alpha = skillService.getAllSkillsAlphabetical();
        List<Skill> alphaList = new ArrayList<>(alpha);
        assertTrue(alphaList.get(0).getSkillName().compareToIgnoreCase(alphaList.get(1).getSkillName()) <= 0,
                "TreeSet must order alphabetically");

        // Collections.frequency
        Skill java = skillService.findByNameExact("Java").orElseThrow();
        int freq = skillService.countTeachersForSkill(java, manager.getAllStudents());
        assertTrue(freq >= 1, "At least one seeded student teaches Java");

        // Add & remove skill
        Skill rust = manager.addCustomSkill("Rust", "Programming");
        assertTrue(skillService.findByNameExact("Rust").isPresent(), "Rust added");
        manager.removeCatalogueSkill(rust.getId());
        assertTrue(skillService.findByNameExact("Rust").isEmpty(), "Rust removed");
    }

    private static void testMatchingAndIncompatibility() throws Exception {
        SkillSwapManager manager = new SkillSwapManager(false);
        Student angad = manager.getStudentService().findByStudentId("2510990033");
        Student diya = manager.getStudentService().findByStudentId("2510990102");

        List<MatchResult> matches = manager.findMatches(angad);
        assertTrue(!matches.isEmpty(), "Matches should be found for Angad");
        assertEquals(MatchResult.MatchType.RECIPROCAL, matches.get(0).getMatchType(),
                "Top match should be RECIPROCAL");
        assertTrue(matches.stream().noneMatch(m -> m.getPartner().getId() == angad.getId()),
                "Self-match must never appear");

        Skill java = manager.getSkillService().findByNameExact("Java").orElseThrow();
        Skill guitar = manager.getSkillService().findByNameExact("Guitar").orElseThrow();

        // Self-exchange must throw ExchangeNotAllowedException
        boolean selfThrown = false;
        try {
            manager.sendRequest(angad, angad, java, java, "Self test");
        } catch (ExchangeNotAllowedException e) {
            selfThrown = true;
        }
        assertTrue(selfThrown, "Self exchange must throw ExchangeNotAllowedException");

        // Incompatible skills (Diya does not teach Guitar)
        boolean incompatibleThrown = false;
        try {
            manager.sendRequest(angad, diya, java, guitar, "Incompatible test");
        } catch (ExchangeNotAllowedException e) {
            incompatibleThrown = true;
        }
        assertTrue(incompatibleThrown, "Requesting a skill partner doesn't teach must throw ExchangeNotAllowedException");
    }

    private static void testRequestsAndSessions() throws Exception {
        SkillSwapManager manager = new SkillSwapManager(false);
        Student s1 = manager.register("", "Test Sender", "sender@test.edu", "password123", "CSE", 3, "Teach Python");
        Student s2 = manager.register("", "Test Receiver", "receiver@test.edu", "password123", "Design", 4, "Teach Figma");
        Skill python = manager.getSkillService().findByNameExact("Python").orElseThrow();
        Skill uiux = manager.getSkillService().findByNameExact("UI/UX Design").orElseThrow();

        manager.addTeachSkill(s1, python);
        manager.addLearnSkill(s1, uiux);
        manager.addTeachSkill(s2, uiux);
        manager.addLearnSkill(s2, python);

        // Send and cancel request
        ExchangeRequest cancelReq = manager.sendRequest(s1, s2, python, uiux, "First try");
        assertEquals(RequestStatus.PENDING, cancelReq.getStatus(), "Initial status PENDING");
        manager.cancelRequest(cancelReq.getId(), s1);
        assertEquals(RequestStatus.CANCELLED, cancelReq.getStatus(), "Cancelled status");

        // Send and accept request -> auto-creates ExchangeSession
        ExchangeRequest acceptReq = manager.sendRequest(s1, s2, python, uiux, "Let's swap!");
        ExchangeSession session = manager.acceptRequest(acceptReq.getId(), s2);
        assertEquals(RequestStatus.ACCEPTED, acceptReq.getStatus(), "Accepted status");
        assertEquals(SessionStatus.SCHEDULED, session.getStatus(), "Session initially SCHEDULED");

        // Update session details & mark IN_PROGRESS -> COMPLETED
        manager.updateSessionDetails(session.getId(), s1, "OOP & Wireframing", "Monday 6:00 PM", 90, "Zoom", "Link shared");
        manager.updateSessionStatus(session.getId(), s1, SessionStatus.IN_PROGRESS, "Started");
        assertEquals(SessionStatus.IN_PROGRESS, session.getStatus(), "Session IN_PROGRESS");
        manager.updateSessionStatus(session.getId(), s2, SessionStatus.COMPLETED, "Completed successfully");
        assertEquals(SessionStatus.COMPLETED, session.getStatus(), "Session COMPLETED");
        assertEquals(RequestStatus.COMPLETED, acceptReq.getStatus(), "Linked request should also be COMPLETED");

        // ListIterator & Iterator purge
        assertTrue(!manager.getExchangeService().getHistoryNewestFirst().isEmpty(), "ListIterator history works");
        int purged = manager.getExchangeService().purgeCancelledFromHistory();
        assertTrue(purged >= 1, "Cancelled request purged via Iterator");
    }

    private static void testFeedbackAndRatings() throws Exception {
        SkillSwapManager manager = new SkillSwapManager(false);
        Student s1 = manager.register("", "Mentor One", "m1@test.edu", "password123", "CSE", 5, "");
        Student s2 = manager.register("", "Learner Two", "l2@test.edu", "password123", "CSE", 2, "");
        Skill java = manager.getSkillService().findByNameExact("Java").orElseThrow();
        Skill video = manager.getSkillService().findByNameExact("Video Editing").orElseThrow();
        manager.addTeachSkill(s1, java);
        manager.addTeachSkill(s2, video);

        ExchangeRequest req = manager.sendRequest(s1, s2, java, video, "Swap");

        // Rating an uncompleted request must fail
        boolean prematureThrown = false;
        try {
            manager.submitFeedback(req.getId(), s2, 5, 5, "Too early");
        } catch (ExchangeNotAllowedException e) {
            prematureThrown = true;
        }
        assertTrue(prematureThrown, "Cannot rate uncompleted exchange");

        ExchangeSession session = manager.acceptRequest(req.getId(), s2);
        manager.updateSessionStatus(session.getId(), s1, SessionStatus.COMPLETED, "Done");

        Feedback fb = manager.submitFeedback(req.getId(), s2, 5, 4, "Very clear!");
        assertEquals(4.5, s1.getAvgRating(), "Average rating recalculated");
        assertEquals(1, s1.getReviewCount(), "Review count incremented");
        assertTrue(fb.getId() > 0, "Feedback ID assigned");
    }

    private static void testRankingsAndStreams() {
        SkillSwapManager manager = new SkillSwapManager(false);
        List<Student> desc = manager.getStudentService().getRankingsByRatingDesc();
        List<Student> asc = manager.getStudentService().getRankingsByRatingAsc();
        assertTrue(desc.get(0).getAvgRating() >= asc.get(0).getAvgRating(), "Collections.sort & reverse ordering");
        assertTrue(manager.getStudentService().getHighestRatedStudent().isPresent(), "Collections.max works");
        assertTrue(manager.getStudentService().getLowestRatedStudent().isPresent(), "Collections.min works");
        assertEquals(3, manager.getStudentService().getTopRatedPage(0, 3).size(), "Stream skip + limit pagination");
        assertTrue(!manager.getSkillService().getMostPopularSkills(manager.getAllStudents(), 5).isEmpty(), "Popular skills stream");
    }

    private static void testMatricesStringsAndGenerics() {
        SkillSwapManager manager = new SkillSwapManager(false);
        List<Student> students = manager.getAllStudents();
        int[][] compat = manager.getMatchingService().buildCompatibilityMatrix(students);
        assertEquals(students.size(), compat.length, "2D compatibility matrix row size");
        assertEquals(0, compat[0][0], "Self-compatibility diagonal must be 0");
        assertEquals(0, compat[1][2], "Zero skill overlap must score 0 compatibility");

        double[][] matrix = manager.getMatchingService().buildSkillRatingMatrix(students);
        assertEquals(3, matrix[0].length, "2D profile matrix has 3 columns");

        String diag = ReportGenerator.demonstrateStringAndWrapperConcepts();
        assertTrue(diag.contains("String Pool"), "String diagnostics generated");

        GenericUtils.RepositoryBox<Student> box = new GenericUtils.RepositoryBox<>();
        students.forEach(box::add);
        assertEquals(students.size(), box.size(), "Generic RepositoryBox works");
        assertTrue(GenericUtils.findMax(students).isPresent(), "Bounded generic findMax works");

        List<User> userDest = new ArrayList<>();
        GenericUtils.copyStudentsInto(students, userDest);
        assertEquals(students.size(), userDest.size(), "Lower-bounded wildcard copyStudentsInto works");
        assertEquals(students.size(), GenericUtils.collectUserSummaries(userDest).size(), "Upper-bounded wildcard works");
    }

    private static void testFileHandling() throws Exception {
        SkillSwapManager manager = new SkillSwapManager(false);
        String exportPath = "reports/test_students_export.csv";
        String backupPath = "reports/test_students_backup.csv";

        int exported = FileManager.exportStudentsToCsv(manager.getAllStudents(), exportPath);
        assertEquals(manager.getAllStudents().size(), exported, "All students exported to CSV");

        long bytes = FileManager.backupFileUsingByteStreams(exportPath, backupPath);
        assertTrue(bytes > 0, "Byte-stream backup copied > 0 bytes");

        FileManager.ImportSummary summary = FileManager.importStudentsFromCsv("data/sample_students.csv", manager);
        assertEquals(2, summary.getImportedCount(), "Sample CSV imported 2 new students");

        List<Skill> tokens = FileManager.parseSkillsWithStreamTokenizer("data/skills_tokens.txt");
        assertEquals(4, tokens.size(), "StreamTokenizer parsed 4 skill tokens");

        // FileNotFoundException check
        boolean fnfThrown = false;
        try {
            FileManager.importStudentsFromCsv("data/does_not_exist.csv", manager);
        } catch (FileNotFoundException e) {
            fnfThrown = true;
        }
        assertTrue(fnfThrown, "Missing CSV must throw FileNotFoundException");

        new File(exportPath).delete();
        new File(backupPath).delete();
    }

    private static void testMultithreading() throws Exception {
        SkillSwapManager manager = new SkillSwapManager(false);
        RequestQueueBuffer buffer = new RequestQueueBuffer(2);
        List<ExchangeRequest> reqs = manager.getAllRequests();

        Thread producer = new Thread(() -> {
            try {
                for (ExchangeRequest r : reqs) buffer.produce(r);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                buffer.markProducerFinished();
            }
        });
        Thread consumer = new Thread(new RequestProcessor(buffer, 10));
        producer.start();
        consumer.start();
        producer.join();
        consumer.join();

        assertEquals(reqs.size(), buffer.getProcessedCount(), "Producer-Consumer processed all requests");

        NotificationThread daemon = new NotificationThread(manager.getExchangeService(), 500);
        assertTrue(daemon.isDaemon(), "NotificationThread must be a daemon thread");
        daemon.start();
        daemon.scanForAlerts();
        assertTrue(!daemon.getLatestNotifications().isEmpty(), "Daemon thread produced notifications");
        daemon.shutdown();
        daemon.join(1000);

        Thread s1 = new Thread(() -> { for (int i = 0; i < 300; i++) buffer.incrementSynchronizedSafe(); });
        Thread s2 = new Thread(() -> { for (int i = 0; i < 300; i++) buffer.incrementSynchronizedSafe(); });
        s1.start();
        s2.start();
        s1.join();
        s2.join();
        assertEquals(600, buffer.getSynchronizedDemoCounter(), "Synchronized counter must be exact");
    }

    private static void testDatabaseErrorHandling() {
        // 1. Unconfigured DB check (no config/db.properties present)
        if (!DBConnection.isConfigured()) {
            boolean threw = false;
            try {
                DBConnection.getConnection();
            } catch (DatabaseException e) {
                threw = true;
                assertTrue(e.getMessage().contains("schema.sql"), "Setup message should guide user");
            }
            assertTrue(threw, "Unconfigured DBConnection must throw DatabaseException");
        }

        // 2. Explicit unreachable DB host/port failure
        boolean connFailed = false;
        try {
            DBConnection.getConnection("jdbc:mysql://127.0.0.1:33999/nonexistent_db?connectTimeout=1000", "baduser", "badpass");
        } catch (DatabaseException e) {
            connFailed = true;
        }
        assertTrue(connFailed, "Invalid JDBC connection must throw DatabaseException");
    }

    private static void testEmptyCollections() {
        StudentService emptyStudents = new StudentService();
        assertTrue(emptyStudents.getHighestRatedStudent().isEmpty(), "Empty student list max should be empty");
        assertTrue(emptyStudents.getLowestRatedStudent().isEmpty(), "Empty student list min should be empty");

        MatchingService matcher = new MatchingService();
        Student lone = new Student("S-1", "Lone", "lone@test.edu", "password123", "CSE", 1);
        assertTrue(matcher.findMatches(lone, List.of(lone)).isEmpty(), "Empty teach skills gives 0 matches");
        assertTrue(GenericUtils.findMax(Collections.<Student>emptyList()).isEmpty(), "Generic findMax on empty list");
    }

    private static void testCredentialValidation() throws Exception {
        SkillSwapManager manager = new SkillSwapManager(false);

        // Password stored trimmed at registration must still log in with the same input.
        Student s = manager.register("", "Space User", "space@test.edu", "  secret123  ", "CSE", 3, "");
        assertTrue(manager.login(s.getStudentId(), "  secret123  ") instanceof Student,
                "Login with the exact registration input (surrounding spaces) must succeed");
        assertTrue(manager.login(s.getStudentId(), "secret123") instanceof Student,
                "Login with the trimmed password must succeed");
        assertTrue(manager.login(s.getStudentId(), "secret124") == null, "Wrong password must still fail");
        assertTrue(manager.login(s.getStudentId(), null) == null, "Null password must fail safely");

        // Email format rules
        String[] badEmails = {"a b@x.com", "a@@b.com", "noatsign.com", "user@domain", "user@.com", "user@x..com"};
        for (String bad : badEmails) {
            boolean rejected = false;
            try {
                InputValidator.validateEmail(bad);
            } catch (InvalidInputException e) {
                rejected = true;
            }
            assertTrue(rejected, "Email should be rejected: " + bad);
        }
        assertEquals("name.surname@chitkara.edu.in", InputValidator.validateEmail(" name.surname@chitkara.edu.in "),
                "Valid multi-part domain email should be accepted and trimmed");

        // Password strength rules
        String[] weakPasswords = {"short1", "abcdefgh", "12345678", "   "};
        for (String weak : weakPasswords) {
            boolean rejected = false;
            try {
                InputValidator.validatePassword(weak);
            } catch (InvalidInputException e) {
                rejected = true;
            }
            assertTrue(rejected, "Weak password should be rejected: '" + weak + "'");
        }
        assertEquals("goodPass9", InputValidator.validatePassword("goodPass9"), "Strong password accepted");
    }
}
