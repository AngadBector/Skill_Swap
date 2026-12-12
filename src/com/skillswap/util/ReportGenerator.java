package com.skillswap.util;

import com.skillswap.enums.RequestStatus;
import com.skillswap.model.ExchangeRequest;
import com.skillswap.model.ExchangeSession;
import com.skillswap.model.Feedback;
import com.skillswap.model.Student;
import com.skillswap.service.SkillSwapManager;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Generates analytical reports and String/Array concept diagnostics.
 * Demonstrates:
 * - StringBuilder for non-synchronized fast multi-line report generation
 * - StringBuffer for thread-safe mutable log/report generation
 * - String immutability, String Pool, String comparison, and Wrapper classes
 * - Lambda expressions, Method References, and Stream API pipelines
 * - Multidimensional arrays (int[][] compatibility matrix and double[][] rating matrix)
 */
public final class ReportGenerator {

    private ReportGenerator() {
    }

    public static String generateFullPlatformReport(SkillSwapManager manager) {
        StringBuilder sb = new StringBuilder();
        List<Student> students = manager.getAllStudents();
        List<ExchangeRequest> requests = manager.getAllRequests();
        List<ExchangeSession> sessions = manager.getExchangeService().getAllSessions();
        List<Feedback> feedback = manager.getFeedbackService().getAllFeedback();

        sb.append("==================================================================\n");
        sb.append("               SKILLSWAP PLATFORM ANALYTICS REPORT                \n");
        sb.append("  Generated: ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append("\n");
        sb.append("==================================================================\n\n");

        sb.append("1. SUMMARY METRICS\n");
        sb.append("   - Total Registered Students : ").append(students.size()).append("\n");
        sb.append("   - Total Catalogue Skills    : ").append(manager.getSkillCatalogue().size()).append("\n");
        sb.append("   - Total Exchange Requests   : ").append(requests.size()).append("\n");
        sb.append("   - Total Exchange Sessions   : ").append(sessions.size()).append("\n");
        sb.append("   - Total Feedback Entries    : ").append(feedback.size()).append("\n\n");

        // Stream API: Request count breakdown by RequestStatus
        Map<RequestStatus, Long> statusCounts = requests.stream()
                .collect(Collectors.groupingBy(ExchangeRequest::getStatus, Collectors.counting()));
        sb.append("2. EXCHANGE REQUESTS BY STATUS\n");
        for (RequestStatus status : RequestStatus.values()) {
            sb.append(String.format("   - %-10s : %d\n", status.name(), statusCounts.getOrDefault(status, 0L)));
        }
        sb.append("\n");

        // Stream API: Most Popular Skills
        sb.append("3. MOST POPULAR SKILLS\n");
        List<Map.Entry<String, Long>> popular = manager.getSkillService().getMostPopularSkills(students, 5);
        int rank = 1;
        for (Map.Entry<String, Long> entry : popular) {
            sb.append(String.format("   %d. %-20s (%d student connections)\n", rank++, entry.getKey(), entry.getValue()));
        }
        sb.append("\n");

        // Stream API: Top Rated Students (>= 4.5)
        sb.append("4. TOP RATED MENTORS (Rating >= 4.5)\n");
        List<Student> topMentors = manager.getStudentService().searchStudents(4.5);
        if (topMentors.isEmpty()) {
            sb.append("   (No mentors rated >= 4.5 yet)\n");
        } else {
            topMentors.stream()
                    .sorted(Comparator.comparingDouble(Student::getAvgRating).reversed())
                    .map(s -> String.format("   * %-18s | ID: %-10s | Dept: %-20s | %.2f/5.0",
                            s.getName(), s.getStudentId(), s.getDepartment(), s.getAvgRating()))
                    .forEach(line -> sb.append(line).append("\n"));
        }
        sb.append("==================================================================\n");
        return sb.toString();
    }

    /**
     * Formats both multidimensional arrays (int[][] compatibility matrix and double[][] profile matrix).
     */
    public static String generateMatrixReport(SkillSwapManager manager) {
        List<Student> students = manager.getAllStudents();
        if (students.isEmpty()) {
            return "No students registered to build compatibility matrices.";
        }
        // Cap display columns to keep console table clean if many students exist
        int limit = Math.min(students.size(), 8);
        List<Student> sample = students.subList(0, limit);

        int[][] compatibility = manager.getMatchingService().buildCompatibilityMatrix(sample);
        double[][] skillRatingMatrix = manager.getMatchingService().buildSkillRatingMatrix(sample);

        StringBuilder sb = new StringBuilder();
        sb.append("\n--- STUDENT-TO-STUDENT COMPATIBILITY MATRIX (Score 0-100) ---\n");
        sb.append(String.format("%-14s", "Student"));
        for (Student col : sample) {
            String shortName = col.getName().split(" ")[0];
            sb.append(String.format("%-9s", shortName.length() > 8 ? shortName.substring(0, 8) : shortName));
        }
        sb.append("\n").append("-".repeat(14 + limit * 9)).append("\n");

        for (int i = 0; i < limit; i++) {
            String rowName = sample.get(i).getName().split(" ")[0];
            sb.append(String.format("%-14s", rowName));
            for (int j = 0; j < limit; j++) {
                sb.append(String.format("%-9d", compatibility[i][j]));
            }
            sb.append("\n");
        }

        sb.append("\n--- SKILL & RATING PROFILE MATRIX ---\n");
        sb.append(String.format("%-20s | %-7s | %-7s | %-10s\n", "Student", "Teach#", "Learn#", "AvgRating"));
        sb.append("-".repeat(54)).append("\n");
        for (int i = 0; i < limit; i++) {
            sb.append(String.format("%-20s | %-7.0f | %-7.0f | %-10.2f\n",
                    sample.get(i).getName(),
                    skillRatingMatrix[i][0],
                    skillRatingMatrix[i][1],
                    skillRatingMatrix[i][2]));
        }
        return sb.toString();
    }

    /**
     * Demonstrates String Immutability, String Pool, Comparison, StringBuilder, StringBuffer, and Wrapper classes.
     */
    public static String demonstrateStringAndWrapperConcepts() {
        StringBuilder report = new StringBuilder();
        report.append("\n--- STRING, STRING POOL, STRINGBUFFER & WRAPPER DIAGNOSTICS ---\n");

        // 1. String Immutability
        String original = "SkillSwap";
        String modified = original.concat(" Platform");
        report.append("1. String Immutability:\n");
        report.append("   original = \"").append(original).append("\" (unchanged after concat)\n");
        report.append("   modified = \"").append(modified).append("\" (new String object created)\n\n");

        // 2. String Pool & Comparison
        String pooledA = "Java";
        String pooledB = "Java";
        String heapC = new String("Java");
        report.append("2. String Pool & Comparison:\n");
        report.append("   pooledA == pooledB (same pool ref)      : ").append(pooledA == pooledB).append("\n");
        report.append("   pooledA == heapC   (pool vs heap obj)   : ").append(pooledA == heapC).append("\n");
        report.append("   pooledA.equals(heapC) (value equality)  : ").append(pooledA.equals(heapC)).append("\n");
        report.append("   pooledA == heapC.intern() (interned)    : ").append(pooledA == heapC.intern()).append("\n");
        report.append("   \"Java\".compareToIgnoreCase(\"python\")    : ").append("Java".compareToIgnoreCase("python")).append("\n\n");

        // 3. StringBuffer (Thread-safe mutable string)
        StringBuffer threadSafeBuffer = new StringBuffer("Audit:");
        threadSafeBuffer.append(" [Validated]").append(" [ThreadSafe]");
        report.append("3. StringBuffer (Synchronized Mutable): ").append(threadSafeBuffer).append("\n\n");

        // 4. Wrapper Classes & Autoboxing/Unboxing
        Integer boxedSem = Integer.valueOf(3);
        int unboxedSem = boxedSem;
        Double boxedRating = 4.95; // autoboxing
        double unboxedRating = boxedRating; // unboxing
        report.append("4. Wrapper Classes (Integer, Double):\n");
        report.append("   Boxed Integer: ").append(boxedSem).append(", Unboxed: ").append(unboxedSem).append("\n");
        report.append("   Boxed Double : ").append(boxedRating).append(", Unboxed: ").append(unboxedRating).append("\n");
        return report.toString();
    }

    /**
     * Builds a thread-safe execution/audit summary using StringBuffer.
     */
    public static String buildThreadSafeAuditLog(List<ExchangeRequest> requests) {
        StringBuffer buffer = new StringBuffer();
        buffer.append("=== EXCHANGE AUDIT LOG ===\n");
        if (requests.isEmpty()) {
            buffer.append("(No exchange requests recorded)\n");
            return buffer.toString();
        }
        for (ExchangeRequest r : requests) {
            buffer.append(r.toString()).append("\n");
        }
        return buffer.toString();
    }
}

