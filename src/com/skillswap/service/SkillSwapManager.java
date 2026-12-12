package com.skillswap.service;

import com.skillswap.database.DBConnection;
import com.skillswap.enums.RequestStatus;
import com.skillswap.enums.SessionStatus;
import com.skillswap.exception.*;
import com.skillswap.model.*;
import com.skillswap.repository.ExchangeRepository;
import com.skillswap.repository.SkillRepository;
import com.skillswap.repository.StudentRepository;

import java.util.*;

/**
 * Unified Application Coordinator / Facade.
 * Connects modular services (StudentService, SkillService, MatchingService,
 * ExchangeService, FeedbackService) with optional MySQL JDBC repositories.
 * Never silently pretends data is saved to MySQL when MySQL is unconfigured/unreachable.
 */
public class SkillSwapManager {

    private final StudentService studentService = new StudentService();
    private final SkillService skillService = new SkillService();
    private final MatchingService matchingService = new MatchingService();
    private final ExchangeService exchangeService = new ExchangeService(matchingService);
    private final FeedbackService feedbackService = new FeedbackService(exchangeService);

    private final StudentRepository studentRepository = new StudentRepository();
    private final SkillRepository skillRepository = new SkillRepository();
    private final ExchangeRepository exchangeRepository = new ExchangeRepository();

    private boolean databaseConnected = false;
    private String databaseStatusMessage = "";
    private String lastPersistenceError = "";

    public SkillSwapManager() {
        this(true);
    }

    /**
     * @param attemptDatabaseConnection set false in pure in-memory unit tests if desired
     */
    public SkillSwapManager(boolean attemptDatabaseConnection) {
        registerDefaultAdmin();
        if (attemptDatabaseConnection) {
            initializeDatabaseOrFallback();
        } else {
            this.databaseConnected = false;
            this.databaseStatusMessage = "In-memory test mode enabled (MySQL JDBC bypassed).";
            seedDemoDatasetInMemory();
        }
    }

    private void registerDefaultAdmin() {
        Admin admin = new Admin(999, "ADMIN-001", "Faculty Coordinator",
                "admin@skillswap.edu", "admin123", "Computer Science", "SUPER_ADMIN");
        studentService.registerAdmin(admin);
    }

    /**
     * Checks MySQL JDBC configuration and loads persistent records if available.
     * If unconfigured or unreachable, clearly records setup instructions and loads demo data in memory.
     */
    public final void initializeDatabaseOrFallback() {
        if (!DBConnection.isConfigured()) {
            this.databaseConnected = false;
            this.databaseStatusMessage = DBConnection.getSetupInstructions();
            seedDemoDatasetInMemory();
            return;
        }

        try {
            String testMsg = DBConnection.testConnection();
            loadFromDatabase();
            this.databaseConnected = true;
            this.databaseStatusMessage = testMsg;
            this.lastPersistenceError = "";
        } catch (DatabaseException e) {
            this.databaseConnected = false;
            this.databaseStatusMessage = "MySQL JDBC unavailable: " + e.getMessage()
                    + "\nRunning in In-Memory Demo Mode (changes will NOT persist to MySQL).";
            if (studentService.getAllStudents().isEmpty()) {
                seedDemoDatasetInMemory();
            }
        }
    }

    /**
     * Attempts to connect to MySQL, seed if empty, or reload records from MySQL.
     */
    public String reconnectAndLoadDatabase() {
        try {
            String msg = DBConnection.testConnection();
            loadFromDatabase();
            this.databaseConnected = true;
            this.databaseStatusMessage = msg;
            this.lastPersistenceError = "";
            return "[SUCCESS] " + msg + " | Loaded " + studentService.getAllStudents().size() + " students.";
        } catch (DatabaseException e) {
            this.databaseConnected = false;
            this.databaseStatusMessage = "MySQL connection failed: " + e.getMessage();
            return "[DB ERROR] " + e.getMessage();
        }
    }

    private void loadFromDatabase() throws DatabaseException {
        List<Skill> dbSkills = skillRepository.findAll();
        List<Student> dbStudents = studentRepository.findAll();

        if (dbSkills.isEmpty() && dbStudents.isEmpty()) {
            // Seed initial demo dataset directly into MySQL so first-time DB setup is rich and usable
            seedDemoDatasetInMemory();
            persistMemoryDatasetToDatabase();
            return;
        }

        // Rebuild in-memory services from database snapshot
        Map<Long, Skill> skillMap = new HashMap<>();
        for (Skill sk : dbSkills) {
            skillService.addSeededSkill(sk);
            skillMap.put(sk.getId(), sk);
        }

        Map<Long, Student> studentMap = new HashMap<>();
        for (Student st : dbStudents) {
            studentService.addSeededStudent(st);
            studentMap.put(st.getId(), st);
        }

        List<ExchangeRequest> dbRequests = exchangeRepository.findAllRequests(studentMap, skillMap);
        for (ExchangeRequest req : dbRequests) {
            exchangeService.addSeededRequest(req);
        }

        List<ExchangeSession> dbSessions = exchangeRepository.findAllSessions(studentMap, skillMap);
        for (ExchangeSession sess : dbSessions) {
            exchangeService.addSeededSession(sess);
        }

        List<Feedback> dbFeedback = exchangeRepository.findAllFeedback(studentMap);
        for (Feedback fb : dbFeedback) {
            feedbackService.addSeededFeedback(fb);
        }
    }

    private void persistMemoryDatasetToDatabase() throws DatabaseException {
        for (Skill sk : skillService.getAllSkills()) {
            skillRepository.save(sk);
        }
        for (Student st : studentService.getAllStudents()) {
            studentRepository.save(st);
            for (Skill teach : st.getTeachSkills()) {
                studentRepository.addStudentSkill(st.getId(), teach.getId(), "TEACH");
            }
            for (Skill learn : st.getLearnSkills()) {
                studentRepository.addStudentSkill(st.getId(), learn.getId(), "LEARN");
            }
        }
        Map<Long, Long> requestIdRemap = new HashMap<>();
        for (ExchangeRequest req : exchangeService.getAllRequests()) {
            long oldId = req.getId();
            exchangeRepository.saveRequest(req);
            requestIdRemap.put(oldId, req.getId());
        }
        for (ExchangeSession sess : exchangeService.getAllSessions()) {
            Long mappedReqId = requestIdRemap.get(sess.getExchangeRequestId());
            if (mappedReqId != null) {
                sess.setExchangeRequestId(mappedReqId);
            }
            exchangeRepository.saveSession(sess);
        }
        for (Feedback fb : feedbackService.getAllFeedback()) {
            Long mappedReqId = requestIdRemap.get(fb.getExchangeRequestId());
            if (mappedReqId != null) {
                fb.setExchangeRequestId(mappedReqId);
            }
            exchangeRepository.saveFeedback(fb);
        }
    }

    private void seedDemoDatasetInMemory() {
        try {
            Skill javaSkill        = skillService.getOrCreateSkill("Java", "Programming");
            Skill pythonSkill      = skillService.getOrCreateSkill("Python", "Programming");
            Skill dsaSkill         = skillService.getOrCreateSkill("Data Structures", "Programming");
            Skill webDevSkill      = skillService.getOrCreateSkill("Web Development", "Programming");
            Skill cppSkill         = skillService.getOrCreateSkill("C++", "Programming");
            Skill jsSkill          = skillService.getOrCreateSkill("JavaScript", "Programming");
            Skill sqlSkill         = skillService.getOrCreateSkill("SQL", "Programming");
            Skill mlSkill          = skillService.getOrCreateSkill("Machine Learning", "AI & Data");
            Skill dataScienceSkill = skillService.getOrCreateSkill("Data Science", "AI & Data");
            Skill videoSkill       = skillService.getOrCreateSkill("Video Editing", "Media");
            Skill photoSkill       = skillService.getOrCreateSkill("Photography", "Media");
            Skill videographySkill = skillService.getOrCreateSkill("Videography", "Media");
            Skill motionSkill      = skillService.getOrCreateSkill("Motion Graphics", "Media");
            Skill contentSkill     = skillService.getOrCreateSkill("Content Creation", "Media");
            Skill graphicSkill     = skillService.getOrCreateSkill("Graphic Design", "Designing");
            Skill uiuxSkill        = skillService.getOrCreateSkill("UI/UX Design", "Designing");
            Skill guitarSkill      = skillService.getOrCreateSkill("Guitar", "Music");
            Skill pianoSkill       = skillService.getOrCreateSkill("Piano", "Music");
            Skill mktgSkill        = skillService.getOrCreateSkill("Digital Marketing", "Marketing");
            Skill cloudSkill       = skillService.getOrCreateSkill("Cloud Computing", "Technology");

            Student angad = new Student(1, "2510990033", "Angad Bector", "angad0033.becse25@chitkara.edu.in",
                    "password123", "Computer Science", 3,
                    "Passionate about Java, full-stack software development and problem solving.", 5.0, 2);
            angad.addTeachSkill(javaSkill);
            angad.addTeachSkill(pythonSkill);
            angad.addTeachSkill(dsaSkill);
            angad.addTeachSkill(webDevSkill);
            angad.addLearnSkill(videoSkill);
            angad.addLearnSkill(graphicSkill);
            angad.addLearnSkill(mlSkill);
            angad.addLearnSkill(guitarSkill);
            studentService.addSeededStudent(angad);

            Student diya = new Student(2, "2510990102", "Diya Verma", "diya@chitkara.edu",
                    "password123", "Animation & Design", 3,
                    "Visual artist, video editor and graphic design enthusiast.", 4.8, 1);
            diya.addTeachSkill(videoSkill);
            diya.addTeachSkill(graphicSkill);
            diya.addTeachSkill(photoSkill);
            diya.addLearnSkill(javaSkill);
            diya.addLearnSkill(pythonSkill);
            studentService.addSeededStudent(diya);

            Student kabir = new Student(3, "2510990145", "Kabir Mehra", "kabir@chitkara.edu",
                    "password123", "Computer Science AI", 3,
                    "Exploring deep learning, computer vision and data analytics.", 4.7, 1);
            kabir.addTeachSkill(mlSkill);
            kabir.addTeachSkill(dataScienceSkill);
            kabir.addLearnSkill(webDevSkill);
            kabir.addLearnSkill(javaSkill);
            studentService.addSeededStudent(kabir);

            Student sarah = new Student(4, "2510990210", "Sarah Khan", "sarah@chitkara.edu",
                    "password123", "UI/UX Design", 3,
                    "Figma designer focusing on modern student user experiences.", 4.9, 1);
            sarah.addTeachSkill(uiuxSkill);
            sarah.addTeachSkill(graphicSkill);
            sarah.addLearnSkill(pythonSkill);
            studentService.addSeededStudent(sarah);

            Student rohan = new Student(5, "2510990103", "Rohan Mehta", "rohan@chitkara.edu",
                    "password123", "Electronics", 3,
                    "Acoustic and electric guitar player and audio producer.", 4.5, 1);
            rohan.addTeachSkill(guitarSkill);
            rohan.addTeachSkill(photoSkill);
            rohan.addLearnSkill(jsSkill);
            rohan.addLearnSkill(sqlSkill);
            studentService.addSeededStudent(rohan);

            Student aryan = new Student(6, "2510990188", "Aryan Sharma", "aryan@chitkara.edu",
                    "password123", "Mechanical Engineering", 3,
                    "YouTube video editor proficient in Premiere Pro.", 4.3, 0);
            aryan.addTeachSkill(videoSkill);
            aryan.addTeachSkill(motionSkill);
            aryan.addLearnSkill(cppSkill);
            studentService.addSeededStudent(aryan);

            Student neha = new Student(7, "2510990234", "Neha Patel", "neha@chitkara.edu",
                    "password123", "Media Studies", 3,
                    "Short-form video content creator and storyteller.", 4.4, 0);
            neha.addTeachSkill(contentSkill);
            neha.addTeachSkill(videographySkill);
            neha.addLearnSkill(mktgSkill);
            studentService.addSeededStudent(neha);

            Student priya = new Student(8, "2510990104", "Priya Singh", "priya@chitkara.edu",
                    "password123", "Marketing", 3,
                    "Growth marketing and cinematic videography specialist.", 4.2, 0);
            priya.addTeachSkill(videographySkill);
            priya.addTeachSkill(mktgSkill);
            priya.addLearnSkill(pythonSkill);
            studentService.addSeededStudent(priya);

            Student tanmay = new Student(9, "2510990312", "Tanmay Joshi", "tanmay@chitkara.edu",
                    "password123", "Computer Science", 5,
                    "Cloud practitioner working with AWS and Docker containers.", 4.6, 0);
            tanmay.addTeachSkill(cloudSkill);
            tanmay.addLearnSkill(dsaSkill);
            studentService.addSeededStudent(tanmay);

            // Seeded Pending Incoming Requests
            ExchangeRequest reqPending1 = new ExchangeRequest(1, diya, angad, videoSkill, javaSkill,
                    "Hi Angad, saw your profile! I would love to learn Java backend in exchange for Video Editing.", 2);
            reqPending1.setStatus(RequestStatus.PENDING);
            exchangeService.addSeededRequest(reqPending1);

            ExchangeRequest reqPending2 = new ExchangeRequest(2, kabir, angad, mlSkill, webDevSkill,
                    "Hey Angad, let's trade Machine Learning fundamentals for Web Development!", 2);
            reqPending2.setStatus(RequestStatus.PENDING);
            exchangeService.addSeededRequest(reqPending2);

            // Seeded Accepted Request + Scheduled Session
            ExchangeRequest reqAccepted = new ExchangeRequest(3, sarah, angad, uiuxSkill, pythonSkill,
                    "Can we schedule a UI/UX for Python mentoring session?", 2);
            reqAccepted.setStatus(RequestStatus.ACCEPTED);
            exchangeService.addSeededRequest(reqAccepted);

            ExchangeSession session1 = new ExchangeSession(1, reqAccepted.getId(), sarah, angad, uiuxSkill,
                    "Figma Wireframing & Python Basics Swap", "Saturday 4:00 PM", 60,
                    "Turing Block Lab 204", "Bring laptops and sample project ideas.");
            session1.setStatus(SessionStatus.SCHEDULED);
            exchangeService.addSeededSession(session1);

            // Seeded Completed Exchanges & Reviews
            ExchangeRequest reqCompleted1 = new ExchangeRequest(4, diya, angad, videoSkill, javaSkill,
                    "Completed Java exchange.", 2);
            reqCompleted1.setStatus(RequestStatus.COMPLETED);
            exchangeService.addSeededRequest(reqCompleted1);

            Feedback fb1 = new Feedback(1, reqCompleted1.getId(), diya, angad, 5, 5,
                    "Angad explains Java core concepts and OOP exceptionally well. Highly recommended mentor!");
            feedbackService.addSeededFeedback(fb1);

            ExchangeRequest reqCompleted2 = new ExchangeRequest(5, sarah, angad, graphicSkill, pythonSkill,
                    "Completed Python exchange.", 2);
            reqCompleted2.setStatus(RequestStatus.COMPLETED);
            exchangeService.addSeededRequest(reqCompleted2);

            Feedback fb2 = new Feedback(2, reqCompleted2.getId(), sarah, angad, 5, 5,
                    "Great programming exchange. Very patient, clear logic, and solved all my doubt sessions.");
            feedbackService.addSeededFeedback(fb2);
        } catch (InvalidSkillException ignored) {
            // Seeding uses curated valid skills
        }
    }

    // ── Coordinated Operations (Services + Transparent JDBC Persistence) ──

    public User login(String studentIdOrEmail, String password) {
        return studentService.login(studentIdOrEmail, password);
    }

    public Student register(String sid, String name, String email, String password,
                            String dept, int semester, String desc) throws DuplicateStudentException {
        Student s = studentService.registerStudent(sid, name, email, password, dept, semester, desc);
        if (databaseConnected) {
            try {
                studentRepository.save(s);
                lastPersistenceError = "";
            } catch (DatabaseException e) {
                lastPersistenceError = "Warning: Student created in memory, but MySQL save failed: " + e.getMessage();
            }
        }
        return s;
    }

    public void updateStudentProfile(String studentId, String name, String email,
                                     String dept, Integer sem, String bio)
            throws StudentNotFoundException, DuplicateStudentException {
        studentService.updateStudentProfile(studentId, name, email, dept, sem, bio);
        if (databaseConnected) {
            Student updated = studentService.findByStudentId(studentId);
            try {
                studentRepository.update(updated);
                lastPersistenceError = "";
            } catch (DatabaseException e) {
                lastPersistenceError = "Warning: Profile updated in memory, but MySQL update failed: " + e.getMessage();
            }
        }
    }

    public Student deleteStudentByStudentId(String studentId) throws StudentNotFoundException {
        Student deleted = studentService.deleteStudentByStudentId(studentId);
        exchangeService.removeRequestsForStudent(deleted.getId());
        if (databaseConnected) {
            try {
                studentRepository.deleteByStudentId(studentId);
                lastPersistenceError = "";
            } catch (DatabaseException e) {
                lastPersistenceError = "Warning: Removed from memory, but MySQL delete failed: " + e.getMessage();
            }
        }
        return deleted;
    }

    public void removeStudent(long numericId) throws StudentNotFoundException {
        Student deleted = studentService.deleteStudentByNumericId(numericId);
        exchangeService.removeRequestsForStudent(deleted.getId());
        if (databaseConnected) {
            try {
                studentRepository.deleteById(numericId);
                lastPersistenceError = "";
            } catch (DatabaseException e) {
                lastPersistenceError = "Warning: Removed from memory, but MySQL delete failed: " + e.getMessage();
            }
        }
    }

    public Skill addCustomSkill(String name, String category) throws InvalidSkillException {
        Skill skill = skillService.getOrCreateSkill(name, category);
        if (databaseConnected) {
            try {
                if (skillRepository.findByName(skill.getSkillName()).isEmpty()) {
                    skillRepository.save(skill);
                }
                lastPersistenceError = "";
            } catch (DatabaseException e) {
                lastPersistenceError = "Warning: Skill added in memory, but MySQL save failed: " + e.getMessage();
            }
        }
        return skill;
    }

    public void removeCatalogueSkill(long skillId) throws InvalidSkillException {
        skillService.removeSkillById(skillId, studentService.getAllStudents());
        if (databaseConnected) {
            try {
                skillRepository.deleteById(skillId);
                lastPersistenceError = "";
            } catch (DatabaseException e) {
                lastPersistenceError = "Warning: Skill removed in memory, but MySQL delete failed: " + e.getMessage();
            }
        }
    }

    public void addTeachSkill(Student student, Skill skill) throws InvalidSkillException {
        skillService.assignTeachSkill(student, skill);
        if (databaseConnected) {
            try {
                studentRepository.addStudentSkill(student.getId(), skill.getId(), "TEACH");
                lastPersistenceError = "";
            } catch (DatabaseException e) {
                lastPersistenceError = "Warning: Added to TEACH list in memory, but MySQL save failed: " + e.getMessage();
            }
        }
    }

    public void addLearnSkill(Student student, Skill skill) throws InvalidSkillException {
        skillService.assignLearnSkill(student, skill);
        if (databaseConnected) {
            try {
                studentRepository.addStudentSkill(student.getId(), skill.getId(), "LEARN");
                lastPersistenceError = "";
            } catch (DatabaseException e) {
                lastPersistenceError = "Warning: Added to LEARN list in memory, but MySQL save failed: " + e.getMessage();
            }
        }
    }

    public void removeTeachSkill(Student student, long skillId) {
        student.removeTeachSkill(skillId);
        if (databaseConnected) {
            try {
                studentRepository.removeStudentSkill(student.getId(), skillId, "TEACH");
                lastPersistenceError = "";
            } catch (DatabaseException e) {
                lastPersistenceError = "Warning: Removed from memory, but MySQL update failed: " + e.getMessage();
            }
        }
    }

    public void removeLearnSkill(Student student, long skillId) {
        student.removeLearnSkill(skillId);
        if (databaseConnected) {
            try {
                studentRepository.removeStudentSkill(student.getId(), skillId, "LEARN");
                lastPersistenceError = "";
            } catch (DatabaseException e) {
                lastPersistenceError = "Warning: Removed from memory, but MySQL update failed: " + e.getMessage();
            }
        }
    }

    public List<MatchResult> findMatches(Student current) {
        return matchingService.findMatches(current, studentService.getAllStudents());
    }

    public ExchangeRequest sendRequest(Student sender, Student receiver, Skill offered, Skill requested, String msg)
            throws InvalidRequestException, ExchangeNotAllowedException {
        ExchangeRequest req = exchangeService.sendRequest(sender, receiver, offered, requested, msg);
        if (databaseConnected) {
            try {
                exchangeRepository.saveRequest(req);
                lastPersistenceError = "";
            } catch (DatabaseException e) {
                lastPersistenceError = "Warning: Request created in memory, but MySQL save failed: " + e.getMessage();
            }
        }
        return req;
    }

    public ExchangeSession acceptRequest(long reqId, Student receiver) throws InvalidRequestException {
        ExchangeSession session = exchangeService.acceptRequest(reqId, receiver);
        if (databaseConnected) {
            try {
                exchangeRepository.updateRequestStatus(reqId, RequestStatus.ACCEPTED);
                exchangeRepository.saveSession(session);
                lastPersistenceError = "";
            } catch (DatabaseException e) {
                lastPersistenceError = "Warning: Accepted in memory, but MySQL save failed: " + e.getMessage();
            }
        }
        return session;
    }

    public void rejectRequest(long reqId, Student receiver) throws InvalidRequestException {
        exchangeService.rejectRequest(reqId, receiver);
        syncRequestStatusToDb(reqId, RequestStatus.REJECTED);
    }

    public void cancelRequest(long reqId, Student sender) throws InvalidRequestException {
        exchangeService.cancelRequest(reqId, sender);
        syncRequestStatusToDb(reqId, RequestStatus.CANCELLED);
    }

    public void completeRequest(long reqId, Student student) throws InvalidRequestException {
        exchangeService.completeRequest(reqId, student);
        syncRequestStatusToDb(reqId, RequestStatus.COMPLETED);
    }

    public ExchangeSession updateSessionDetails(long sessionId, Student participant,
                                                String topic, String time, int duration, String mode, String notes)
            throws InvalidRequestException {
        ExchangeSession session = exchangeService.updateSessionDetails(sessionId, participant, topic, time, duration, mode, notes);
        if (databaseConnected) {
            try {
                exchangeRepository.updateSession(session);
                lastPersistenceError = "";
            } catch (DatabaseException e) {
                lastPersistenceError = "Warning: Session updated in memory, but MySQL update failed: " + e.getMessage();
            }
        }
        return session;
    }

    public ExchangeSession updateSessionStatus(long sessionId, Student participant, SessionStatus status, String notes)
            throws InvalidRequestException {
        ExchangeSession session = exchangeService.updateSessionStatus(sessionId, participant, status, notes);
        if (databaseConnected) {
            try {
                exchangeRepository.updateSession(session);
                if (status == SessionStatus.COMPLETED) {
                    exchangeRepository.updateRequestStatus(session.getExchangeRequestId(), RequestStatus.COMPLETED);
                }
                lastPersistenceError = "";
            } catch (DatabaseException e) {
                lastPersistenceError = "Warning: Session status updated in memory, but MySQL update failed: " + e.getMessage();
            }
        }
        return session;
    }

    public Feedback submitFeedback(long reqId, Student reviewer, int teachRating, int overallRating, String comment)
            throws InvalidRequestException, ExchangeNotAllowedException {
        Feedback fb = feedbackService.submitFeedback(reqId, reviewer, teachRating, overallRating, comment);
        if (databaseConnected) {
            try {
                exchangeRepository.saveFeedback(fb);
                studentRepository.update(fb.getReviewedStudent());
                lastPersistenceError = "";
            } catch (DatabaseException e) {
                lastPersistenceError = "Warning: Feedback recorded in memory, but MySQL save failed: " + e.getMessage();
            }
        }
        return fb;
    }

    private void syncRequestStatusToDb(long reqId, RequestStatus status) {
        if (databaseConnected) {
            try {
                exchangeRepository.updateRequestStatus(reqId, status);
                lastPersistenceError = "";
            } catch (DatabaseException e) {
                lastPersistenceError = "Warning: Updated in memory, but MySQL update failed: " + e.getMessage();
            }
        }
    }

    // ── Delegated Getters & Service Accessors ────────────────────────────

    public List<Skill> getSkillCatalogue() { return skillService.getAllSkills(); }
    public List<Student> getAllStudents() { return studentService.getAllStudents(); }
    public List<ExchangeRequest> getAllRequests() { return exchangeService.getAllRequests(); }
    public List<ExchangeRequest> getReceivedRequests(Student s) { return exchangeService.getReceivedRequests(s); }
    public List<ExchangeRequest> getSentRequests(Student s) { return exchangeService.getSentRequests(s); }
    public List<ExchangeRequest> getCompletedRequestsFor(Student s) { return exchangeService.getCompletedRequestsFor(s); }
    public List<Feedback> getReviewsFor(Student s) { return feedbackService.getReviewsFor(s); }
    public boolean hasReviewed(long reqId, Student reviewer) { return feedbackService.hasReviewed(reqId, reviewer); }

    public StudentService getStudentService() { return studentService; }
    public SkillService getSkillService() { return skillService; }
    public MatchingService getMatchingService() { return matchingService; }
    public ExchangeService getExchangeService() { return exchangeService; }
    public FeedbackService getFeedbackService() { return feedbackService; }

    public boolean isDatabaseConnected() { return databaseConnected; }
    public String getDatabaseStatusMessage() { return databaseStatusMessage; }
    public String getLastPersistenceError() { return lastPersistenceError; }
}
