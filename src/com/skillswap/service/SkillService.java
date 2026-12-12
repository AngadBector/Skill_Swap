package com.skillswap.service;

import com.skillswap.exception.InvalidSkillException;
import com.skillswap.interfaces.SkillFilter;
import com.skillswap.model.Skill;
import com.skillswap.model.Student;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Manages the Skill Catalogue and student skill associations.
 * Demonstrates:
 * - HashSet<Skill> (fast O(1) uniqueness check)
 * - LinkedHashSet<Skill> (maintains insertion order)
 * - TreeSet<Skill> (maintains alphabetical sorted order via Comparable<Skill>)
 * - Collections.frequency() and Stream API groupingBy/counting
 */
public class SkillService {

    private final HashSet<Skill> uniqueSkillSet = new HashSet<>();
    private final LinkedHashSet<Skill> insertionOrderedSkills = new LinkedHashSet<>();
    private final TreeSet<Skill> alphabeticalSkills = new TreeSet<>();
    private final ArrayList<Skill> catalogueList = new ArrayList<>();

    private long nextSkillId = 1;

    public synchronized Skill addSkill(String name, String category) throws InvalidSkillException {
        if (name == null || name.trim().isEmpty()) {
            throw new InvalidSkillException("Skill name cannot be empty.");
        }
        String cleanName = name.trim();
        String cleanCat = (category != null && !category.isBlank()) ? category.trim() : "General";

        Skill candidate = new Skill(nextSkillId, cleanName, cleanCat);
        if (uniqueSkillSet.contains(candidate)) {
            throw new InvalidSkillException("Skill already exists in catalogue: " + cleanName);
        }
        nextSkillId++;
        addSeededSkill(candidate);
        return candidate;
    }

    /**
     * Adds a skill if missing, or returns the existing one (useful for custom skills & seeding).
     */
    public synchronized Skill getOrCreateSkill(String name, String category) throws InvalidSkillException {
        if (name == null || name.trim().isEmpty()) {
            throw new InvalidSkillException("Skill name cannot be empty.");
        }
        Optional<Skill> existing = findByNameExact(name.trim());
        if (existing.isPresent()) {
            return existing.get();
        }
        return addSkill(name, category);
    }

    public synchronized void addSeededSkill(Skill skill) {
        if (skill.getId() <= 0) {
            skill.setId(nextSkillId++);
        } else if (skill.getId() >= nextSkillId) {
            nextSkillId = skill.getId() + 1;
        }
        if (!uniqueSkillSet.contains(skill)) {
            uniqueSkillSet.add(skill);
            insertionOrderedSkills.add(skill);
            alphabeticalSkills.add(skill);
            catalogueList.add(skill);
        }
    }

    public synchronized void removeSkillById(long skillId, List<Student> allStudents) throws InvalidSkillException {
        Skill target = null;
        for (Skill s : catalogueList) {
            if (s.getId() == skillId) {
                target = s;
                break;
            }
        }
        if (target == null) {
            throw new InvalidSkillException("Skill not found with ID: " + skillId);
        }
        uniqueSkillSet.remove(target);
        insertionOrderedSkills.remove(target);
        alphabeticalSkills.remove(target);
        catalogueList.remove(target);

        if (allStudents != null) {
            for (Student st : allStudents) {
                st.removeTeachSkill(skillId);
                st.removeLearnSkill(skillId);
            }
        }
    }

    public synchronized Optional<Skill> findByNameExact(String name) {
        if (name == null) return Optional.empty();
        String clean = name.trim();
        return catalogueList.stream()
                .filter(s -> s.getSkillName().equalsIgnoreCase(clean))
                .findFirst();
    }

    public synchronized Optional<Skill> findById(long id) {
        return catalogueList.stream().filter(s -> s.getId() == id).findFirst();
    }

    public synchronized List<Skill> searchSkills(String query) {
        if (query == null || query.isBlank()) return getAllSkillsInsertionOrder();
        String q = query.trim().toLowerCase();
        // Uses custom @FunctionalInterface SkillFilter with a Lambda expression
        return filterSkills(skill ->
                skill.getSkillName().toLowerCase().contains(q)
                        || skill.getCategory().toLowerCase().contains(q));
    }

    public synchronized List<Skill> filterSkills(SkillFilter filter) {
        return catalogueList.stream()
                .filter(filter::matches)
                .collect(Collectors.toList());
    }

    public synchronized Map<String, List<Skill>> categorizeSkills() {
        return catalogueList.stream()
                .collect(Collectors.groupingBy(Skill::getCategory, TreeMap::new, Collectors.toList()));
    }

    public synchronized void assignTeachSkill(Student student, Skill skill) throws InvalidSkillException {
        if (student == null || skill == null) {
            throw new InvalidSkillException("Student and Skill must not be null.");
        }
        if (student.getTeachSkills().contains(skill)) {
            throw new InvalidSkillException("Skill already in your TEACH list: " + skill.getSkillName());
        }
        student.addTeachSkill(skill);
    }

    public synchronized void assignLearnSkill(Student student, Skill skill) throws InvalidSkillException {
        if (student == null || skill == null) {
            throw new InvalidSkillException("Student and Skill must not be null.");
        }
        if (student.getLearnSkills().contains(skill)) {
            throw new InvalidSkillException("Skill already in your LEARN list: " + skill.getSkillName());
        }
        student.addLearnSkill(skill);
    }

    /**
     * Demonstrates Collections.frequency() by counting how many students teach a skill.
     */
    public synchronized int countTeachersForSkill(Skill skill, List<Student> students) {
        if (skill == null || students == null) return 0;
        List<Skill> allOffered = new ArrayList<>();
        for (Student s : students) {
            allOffered.addAll(s.getTeachSkills());
        }
        return Collections.frequency(allOffered, skill);
    }

    /**
     * Stream API demo: returns most popular skills ranked by how many students teach/want them.
     */
    public synchronized List<Map.Entry<String, Long>> getMostPopularSkills(List<Student> students, int topN) {
        Map<String, Long> counts = students.stream()
                .flatMap(s -> {
                    List<Skill> combined = new ArrayList<>(s.getTeachSkills());
                    combined.addAll(s.getLearnSkills());
                    return combined.stream();
                })
                .collect(Collectors.groupingBy(Skill::getSkillName, Collectors.counting()));

        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(topN)
                .collect(Collectors.toList());
    }

    public synchronized List<Skill> getAllSkills() {
        return Collections.unmodifiableList(new ArrayList<>(catalogueList));
    }

    public synchronized List<Skill> getAllSkillsInsertionOrder() {
        return new ArrayList<>(insertionOrderedSkills);
    }

    public synchronized Set<Skill> getAllSkillsAlphabetical() {
        return new TreeSet<>(alphabeticalSkills);
    }

    public synchronized Set<Skill> getUniqueSkillSet() {
        return new HashSet<>(uniqueSkillSet);
    }
}

