package com.skillswap.service;

import com.skillswap.exception.DuplicateStudentException;
import com.skillswap.exception.InvalidInputException;
import com.skillswap.exception.StudentNotFoundException;
import com.skillswap.model.Admin;
import com.skillswap.model.Student;
import com.skillswap.model.User;
import com.skillswap.util.InputValidator;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Manages Student & User lifecycle using appropriate Java Collections:
 * - ArrayList<Student> for indexed student collection
 * - HashMap<String, Student> for O(1) Student ID lookup/login
 * - LinkedHashMap<String, Student> for preserving registration order
 * - TreeMap<String, Student> for sorted Student ID lookup/display
 */
public class StudentService {

    private final ArrayList<Student> studentList = new ArrayList<>();
    private final HashMap<String, Student> studentByIdMap = new HashMap<>();
    private final LinkedHashMap<String, Student> orderedStudentsMap = new LinkedHashMap<>();
    private final TreeMap<String, Student> sortedIdStudentsMap = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final Map<String, User> usersByEmail = new HashMap<>();

    private long nextDbId = 1;

    public synchronized void registerAdmin(Admin admin) {
        if (admin != null && admin.getEmail() != null) {
            usersByEmail.put(admin.getEmail().toLowerCase(), admin);
        }
    }

    /**
     * Registers a new student. If studentId is null/blank, generates a unique Student ID.
     */
    public synchronized Student registerStudent(String studentId, String name, String email, String password,
                                                String department, int semester, String description)
            throws DuplicateStudentException {

        String cleanName = InputValidator.requireNonBlank(name, "Name");
        String cleanEmail = InputValidator.validateEmail(email);
        String cleanPassword = InputValidator.validatePassword(password);
        String cleanDept = InputValidator.requireNonBlank(department, "Department");
        if (semester < 1 || semester > 8) {
            throw new InvalidInputException("Semester must be between 1 and 8.");
        }

        String resolvedSid = (studentId == null || studentId.isBlank())
                ? generateNextAvailableStudentId()
                : studentId.trim();

        if (studentByIdMap.containsKey(resolvedSid.toLowerCase())) {
            throw new DuplicateStudentException("Student ID already exists: " + resolvedSid);
        }
        if (usersByEmail.containsKey(cleanEmail.toLowerCase())) {
            throw new DuplicateStudentException("Email already registered: " + cleanEmail);
        }

        Student student = new Student(
                nextDbId++,
                resolvedSid,
                cleanName,
                cleanEmail,
                cleanPassword,
                cleanDept,
                semester,
                description != null ? description.trim() : "",
                0.0,
                0
        );
        addSeededStudent(student);
        return student;
    }

    /**
     * Generates a unique Student ID guaranteeing no collision with existing records.
     */
    public synchronized String generateNextAvailableStudentId() {
        String candidate;
        do {
            candidate = Student.generateUniqueStudentId();
        } while (studentByIdMap.containsKey(candidate.toLowerCase()));
        return candidate;
    }

    /**
     * Internal/repository insertion helper that synchronizes all student collections.
     */
    public synchronized void addSeededStudent(Student student) {
        if (student.getId() <= 0) {
            student.setId(nextDbId++);
        } else if (student.getId() >= nextDbId) {
            nextDbId = student.getId() + 1;
        }
        Student.ensureSuffixAbove(student.getStudentId());

        studentList.add(student);
        String sidKey = student.getStudentId().toLowerCase();
        studentByIdMap.put(sidKey, student);
        orderedStudentsMap.put(student.getStudentId(), student);
        sortedIdStudentsMap.put(student.getStudentId(), student);
        if (student.getEmail() != null) {
            usersByEmail.put(student.getEmail().toLowerCase(), student);
        }
    }

    /**
     * Authenticates a Student or Admin by Student ID OR Email plus password.
     */
    public synchronized User login(String identifier, String password) {
        if (identifier == null || password == null) return null;
        String key = identifier.trim().toLowerCase();

        // 1. Primary lookup by Student ID (HashMap O(1))
        User user = studentByIdMap.get(key);
        // 2. Fallback lookup by Email (supports both Student and Admin)
        if (user == null) {
            user = usersByEmail.get(key);
        }
        if (user != null && passwordsMatch(user.getPassword(), password)) {
            return user;
        }
        return null;
    }

    /**
     * Compares the stored password with a login attempt. The attempt is normalized
     * the same way as at registration (surrounding spaces removed), and the check
     * runs in constant time so response timing does not leak how many characters matched.
     */
    private static boolean passwordsMatch(String stored, String attempt) {
        if (stored == null) {
            return false;
        }
        byte[] expected = stored.getBytes(StandardCharsets.UTF_8);
        byte[] actual = InputValidator.normalizePassword(attempt).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expected, actual);
    }

    public synchronized Student findByStudentId(String studentId) throws StudentNotFoundException {
        if (studentId == null || studentId.isBlank()) {
            throw new StudentNotFoundException("Student ID cannot be empty.");
        }
        Student s = studentByIdMap.get(studentId.trim().toLowerCase());
        if (s == null) {
            throw new StudentNotFoundException("No student found with Student ID: " + studentId);
        }
        return s;
    }

    public synchronized Student findByNumericId(long id) throws StudentNotFoundException {
        for (Student s : studentList) {
            if (s.getId() == id) {
                return s;
            }
        }
        throw new StudentNotFoundException("No student found with ID: " + id);
    }

    public synchronized void updateStudentProfile(String studentId, String newName, String newEmail,
                                                  String newDepartment, Integer newSemester, String newBio)
            throws StudentNotFoundException, DuplicateStudentException {
        Student s = findByStudentId(studentId);
        if (newName != null && !newName.isBlank()) {
            s.setName(newName.trim());
        }
        if (newEmail != null && !newEmail.isBlank()) {
            String validEmail = InputValidator.validateEmail(newEmail);
            User existing = usersByEmail.get(validEmail.toLowerCase());
            if (existing != null && existing.getId() != s.getId()) {
                throw new DuplicateStudentException("Email already in use: " + validEmail);
            }
            if (s.getEmail() != null) {
                usersByEmail.remove(s.getEmail().toLowerCase());
            }
            s.setEmail(validEmail);
            usersByEmail.put(validEmail.toLowerCase(), s);
        }
        if (newDepartment != null && !newDepartment.isBlank()) {
            s.setDepartment(newDepartment.trim());
        }
        if (newSemester != null) {
            if (newSemester < 1 || newSemester > 8) {
                throw new InvalidInputException("Semester must be between 1 and 8.");
            }
            s.setSemester(newSemester);
        }
        if (newBio != null && !newBio.isBlank()) {
            s.setDescription(newBio.trim());
        }
    }

    /**
     * Removes a student across all collections using an explicit Iterator.
     */
    public synchronized Student deleteStudentByStudentId(String studentId) throws StudentNotFoundException {
        Student target = findByStudentId(studentId);
        removeFromCollections(target);
        return target;
    }

    public synchronized Student deleteStudentByNumericId(long numericId) throws StudentNotFoundException {
        Student target = findByNumericId(numericId);
        removeFromCollections(target);
        return target;
    }

    private void removeFromCollections(Student target) {
        Iterator<Student> iterator = studentList.iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getId() == target.getId()) {
                iterator.remove();
                break;
            }
        }
        studentByIdMap.remove(target.getStudentId().toLowerCase());
        orderedStudentsMap.remove(target.getStudentId());
        sortedIdStudentsMap.remove(target.getStudentId());
        if (target.getEmail() != null) {
            usersByEmail.remove(target.getEmail().toLowerCase());
        }
    }

    // ── Collection Views ─────────────────────────────────────────────────

    public synchronized List<Student> getAllStudents() {
        return Collections.unmodifiableList(new ArrayList<>(studentList));
    }

    /**
     * Returns students in exact registration order (LinkedHashMap).
     */
    public synchronized List<Student> getStudentsInRegistrationOrder() {
        return new ArrayList<>(orderedStudentsMap.values());
    }

    /**
     * Returns students sorted ascending by Student ID (TreeMap).
     */
    public synchronized List<Student> getStudentsSortedById() {
        return new ArrayList<>(sortedIdStudentsMap.values());
    }

    public synchronized List<User> getAllUsersIncludingAdmins() {
        return new ArrayList<>(usersByEmail.values());
    }

    // ── Method Overloading: Search Students ──────────────────────────────

    /**
     * Overload 1: Search students by name or student ID keyword.
     */
    public synchronized List<Student> searchStudents(String keyword) {
        if (keyword == null || keyword.isBlank()) return getAllStudents();
        String q = keyword.trim().toLowerCase();
        return studentList.stream()
                .filter(s -> s.getName().toLowerCase().contains(q)
                        || s.getStudentId().toLowerCase().contains(q)
                        || s.getDepartment().toLowerCase().contains(q))
                .collect(Collectors.toList());
    }

    /**
     * Overload 2: Search students by department and minimum semester.
     */
    public synchronized List<Student> searchStudents(String department, int minSemester) {
        return studentList.stream()
                .filter(s -> s.getDepartment().equalsIgnoreCase(department.trim())
                        && s.getSemester() >= minSemester)
                .collect(Collectors.toList());
    }

    /**
     * Overload 3: Search students with average rating >= minRating.
     */
    public synchronized List<Student> searchStudents(double minRating) {
        return studentList.stream()
                .filter(s -> s.getAvgRating() >= minRating)
                .sorted(Comparator.comparingDouble(Student::getAvgRating).reversed())
                .collect(Collectors.toList());
    }

    // ── Sorting, Collections utilities & Streams ─────────────────────────

    public synchronized List<Student> getRankingsByRatingDesc() {
        List<Student> copy = new ArrayList<>(studentList);
        Collections.sort(copy); // Uses Student.compareTo (highest rating first)
        return copy;
    }

    public synchronized List<Student> getRankingsByRatingAsc() {
        List<Student> copy = new ArrayList<>(studentList);
        Collections.sort(copy);
        Collections.reverse(copy); // Demonstrates Collections.reverse()
        return copy;
    }

    public synchronized List<Student> getStudentsSortedByName() {
        List<Student> copy = new ArrayList<>(studentList);
        copy.sort(Comparator.comparing(Student::getName, String.CASE_INSENSITIVE_ORDER));
        return copy;
    }

    public synchronized List<Student> getTopRatedPage(int pageIndex, int pageSize) {
        return studentList.stream()
                .sorted(Comparator.comparingDouble(Student::getAvgRating).reversed()
                        .thenComparing(Student::getName))
                .skip((long) pageIndex * pageSize)
                .limit(pageSize)
                .collect(Collectors.toList());
    }

    public synchronized Optional<Student> getHighestRatedStudent() {
        if (studentList.isEmpty()) return Optional.empty();
        // Note: Student.compareTo puts highest rating first, so we use explicit rating Comparator
        return Optional.of(Collections.max(studentList, Comparator.comparingDouble(Student::getAvgRating)));
    }

    public synchronized Optional<Student> getLowestRatedStudent() {
        if (studentList.isEmpty()) return Optional.empty();
        return Optional.of(Collections.min(studentList, Comparator.comparingDouble(Student::getAvgRating)));
    }

    /**
     * Stream API demo: find students teaching a specific skill (e.g., "Java").
     */
    public synchronized List<Student> findStudentsOfferingSkill(String skillName) {
        if (skillName == null || skillName.isBlank()) return Collections.emptyList();
        String target = skillName.trim();
        return studentList.stream()
                .filter(s -> s.teaches(target))
                .sorted(Comparator.comparingDouble(Student::getAvgRating).reversed())
                .collect(Collectors.toList());
    }

    /**
     * Stream API demo: find students sharing at least one common learning interest.
     */
    public synchronized List<Student> findStudentsWithCommonInterests(Student target) {
        if (target == null || target.getLearnSkills().isEmpty()) return Collections.emptyList();
        return studentList.stream()
                .filter(other -> other.getId() != target.getId())
                .filter(other -> other.getLearnSkills().stream()
                        .anyMatch(skill -> target.wantsToLearn(skill.getSkillName())))
                .distinct()
                .collect(Collectors.toList());
    }
}

