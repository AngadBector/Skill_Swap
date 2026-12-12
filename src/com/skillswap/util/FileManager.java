package com.skillswap.util;

import com.skillswap.exception.DuplicateStudentException;
import com.skillswap.exception.InvalidInputException;
import com.skillswap.exception.InvalidSkillException;
import com.skillswap.model.Skill;
import com.skillswap.model.Student;
import com.skillswap.service.SkillSwapManager;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Handles file persistence, CSV import/export, byte-stream backup, and StreamTokenizer parsing.
 * Demonstrates:
 * - FileReader & FileWriter (character streams)
 * - FileInputStream & FileOutputStream (byte streams)
 * - StreamTokenizer
 * - try-catch-finally, multiple catch blocks, multi-catch, and file validation
 */
public final class FileManager {

    private FileManager() {
    }

    /**
     * Exports all student records to a CSV file using FileWriter + BufferedWriter (Character Streams).
     */
    public static int exportStudentsToCsv(List<Student> students, String filePath) throws IOException {
        String cleanPath = validateOutputPath(filePath);
        File file = new File(cleanPath);
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs();
        }

        int count = 0;
        try (FileWriter fw = new FileWriter(file);
             BufferedWriter bw = new BufferedWriter(fw)) {

            bw.write("student_id,name,email,department,semester,avg_rating,review_count,teach_skills,learn_skills,bio");
            bw.newLine();

            for (Student s : students) {
                String teach = s.getTeachSkills().stream()
                        .map(Skill::getSkillName)
                        .collect(Collectors.joining(";"));
                String learn = s.getLearnSkills().stream()
                        .map(Skill::getSkillName)
                        .collect(Collectors.joining(";"));

                bw.write(String.format("%s,%s,%s,%s,%d,%.2f,%d,%s,%s,%s",
                        escapeCsv(s.getStudentId()),
                        escapeCsv(s.getName()),
                        escapeCsv(s.getEmail()),
                        escapeCsv(s.getDepartment()),
                        s.getSemester(),
                        s.getAvgRating(),
                        s.getReviewCount(),
                        escapeCsv(teach),
                        escapeCsv(learn),
                        escapeCsv(s.getDescription())));
                bw.newLine();
                count++;
            }
        }
        return count;
    }

    /**
     * Imports student records from a CSV file using FileReader + BufferedReader.
     * Demonstrates multiple catch blocks and multi-catch error handling.
     */
    public static ImportSummary importStudentsFromCsv(String filePath, SkillSwapManager manager)
            throws IOException {
        File file = validateInputFile(filePath, ".csv");

        int imported = 0;
        int skipped = 0;
        List<String> errors = new ArrayList<>();

        try (FileReader fr = new FileReader(file);
             BufferedReader br = new BufferedReader(fr)) {

            String line;
            int lineNum = 0;
            while ((line = br.readLine()) != null) {
                lineNum++;
                if (line.isBlank()) continue;
                if (lineNum == 1 && line.toLowerCase().startsWith("student_id,")) {
                    continue; // Skip CSV header row
                }

                try {
                    String[] cols = parseCsvLine(line);
                    if (cols.length < 5) {
                        throw new InvalidInputException("Expected at least 5 columns (student_id,name,email,department,semester).");
                    }
                    String sid = cols[0].trim();
                    String name = cols[1].trim();
                    String email = cols[2].trim();
                    String dept = cols[3].trim();
                    int semester = InputValidator.parseBoundedInt(cols[4], "Semester", 1, 8);
                    String teachRaw = cols.length > 7 ? cols[7] : "";
                    String learnRaw = cols.length > 8 ? cols[8] : "";
                    String bio = cols.length > 9 ? cols[9] : "Imported via CSV";

                    Student student = manager.register(sid, name, email, "password123", dept, semester, bio);

                    attachSkillsFromSemicolonList(teachRaw, true, student, manager);
                    attachSkillsFromSemicolonList(learnRaw, false, student, manager);
                    imported++;
                } catch (DuplicateStudentException e) {
                    skipped++;
                    errors.add("Line " + lineNum + " skipped (duplicate): " + e.getMessage());
                } catch (InvalidInputException | InvalidSkillException e) {
                    // Multi-catch block demonstrating catching multiple unrelated exceptions together
                    skipped++;
                    errors.add("Line " + lineNum + " invalid: " + e.getMessage());
                }
            }
        }
        return new ImportSummary(imported, skipped, errors);
    }

    /**
     * Saves a generated text report to disk using FileWriter.
     */
    public static void saveReportToFile(String content, String filePath) throws IOException {
        String cleanPath = validateOutputPath(filePath);
        File file = new File(cleanPath);
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs();
        }
        try (FileWriter writer = new FileWriter(file)) {
            writer.write(content);
        }
    }

    /**
     * Copies a file byte-by-byte using FileInputStream and FileOutputStream (Byte Streams)
     * and demonstrates explicit try-catch-finally resource cleanup.
     */
    public static long backupFileUsingByteStreams(String sourcePath, String destinationPath) throws IOException {
        File source = validateInputFile(sourcePath, null);
        String cleanDest = validateOutputPath(destinationPath);
        File dest = new File(cleanDest);
        if (dest.getParentFile() != null) {
            dest.getParentFile().mkdirs();
        }

        FileInputStream fis = null;
        FileOutputStream fos = null;
        long totalBytes = 0;

        try {
            fis = new FileInputStream(source);
            fos = new FileOutputStream(dest);

            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                fos.write(buffer, 0, bytesRead);
                totalBytes += bytesRead;
            }
            fos.flush();
            return totalBytes;
        } catch (FileNotFoundException e) {
            throw new FileNotFoundException("Backup source file missing: " + sourcePath);
        } catch (IOException e) {
            throw new IOException("Byte-stream backup failed: " + e.getMessage(), e);
        } finally {
            if (fis != null) {
                try { fis.close(); } catch (IOException ignored) {}
            }
            if (fos != null) {
                try { fos.close(); } catch (IOException ignored) {}
            }
        }
    }

    /**
     * Parses structured skill definitions (e.g., "Docker" "DevOps" 1) using StreamTokenizer.
     */
    public static List<Skill> parseSkillsWithStreamTokenizer(String filePath) throws IOException {
        File file = validateInputFile(filePath, null);
        List<Skill> parsedSkills = new ArrayList<>();

        try (FileReader reader = new FileReader(file)) {
            StreamTokenizer tokenizer = new StreamTokenizer(reader);
            tokenizer.commentChar('#');
            tokenizer.quoteChar('"');
            tokenizer.eolIsSignificant(true);

            List<String> rowTokens = new ArrayList<>();
            int tokenType;
            while ((tokenType = tokenizer.nextToken()) != StreamTokenizer.TT_EOF) {
                if (tokenType == StreamTokenizer.TT_EOL) {
                    if (rowTokens.size() >= 2) {
                        parsedSkills.add(new Skill(rowTokens.get(0), rowTokens.get(1)));
                    }
                    rowTokens.clear();
                } else if (tokenType == StreamTokenizer.TT_WORD || tokenType == '"') {
                    rowTokens.add(tokenizer.sval);
                } else if (tokenType == StreamTokenizer.TT_NUMBER) {
                    rowTokens.add(String.valueOf((int) tokenizer.nval));
                }
            }
            if (rowTokens.size() >= 2) {
                parsedSkills.add(new Skill(rowTokens.get(0), rowTokens.get(1)));
            }
        }
        return parsedSkills;
    }

    private static void attachSkillsFromSemicolonList(String raw, boolean isTeach, Student student, SkillSwapManager manager)
            throws InvalidSkillException {
        if (raw == null || raw.isBlank()) return;
        String[] parts = raw.split(";");
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) continue;
            Skill sk = manager.addCustomSkill(trimmed, "Imported");
            if (isTeach) {
                if (!student.getTeachSkills().contains(sk)) manager.addTeachSkill(student, sk);
            } else {
                if (!student.getLearnSkills().contains(sk)) manager.addLearnSkill(student, sk);
            }
        }
    }

    private static File validateInputFile(String filePath, String requiredExtension) throws IOException {
        if (filePath == null || filePath.isBlank()) {
            throw new InvalidInputException("File path cannot be empty.");
        }
        File file = new File(filePath.trim());
        if (!file.exists()) {
            throw new FileNotFoundException("File not found: " + file.getPath());
        }
        if (!file.isFile() || !file.canRead()) {
            throw new IOException("Path is not a readable file: " + file.getPath());
        }
        if (requiredExtension != null && !file.getName().toLowerCase().endsWith(requiredExtension)) {
            throw new InvalidInputException("Expected a " + requiredExtension + " file: " + file.getName());
        }
        return file;
    }

    private static String validateOutputPath(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            throw new InvalidInputException("Output file path cannot be empty.");
        }
        return filePath.trim();
    }

    private static String escapeCsv(String value) {
        if (value == null) return "";
        String clean = value.replace("\r", " ").replace("\n", " ");
        if (clean.contains(",") || clean.contains("\"")) {
            return "\"" + clean.replace("\"", "\"\"") + "\"";
        }
        return clean;
    }

    private static String[] parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString());
        return fields.toArray(new String[0]);
    }

    public static class ImportSummary {
        private final int importedCount;
        private final int skippedCount;
        private final List<String> messages;

        public ImportSummary(int importedCount, int skippedCount, List<String> messages) {
            this.importedCount = importedCount;
            this.skippedCount = skippedCount;
            this.messages = messages;
        }

        public int getImportedCount() { return importedCount; }
        public int getSkippedCount() { return skippedCount; }
        public List<String> getMessages() { return messages; }
    }
}

