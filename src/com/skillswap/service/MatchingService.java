package com.skillswap.service;

import com.skillswap.exception.ExchangeNotAllowedException;
import com.skillswap.model.MatchResult;
import com.skillswap.model.MatchResult.MatchType;
import com.skillswap.model.Skill;
import com.skillswap.model.Student;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Core Skill Matching Engine.
 * Finds reciprocal (2-way barter), partial, and alternative matches,
 * prevents self-exchanges, and builds 2D compatibility matrices.
 */
public class MatchingService {

    private static final Map<String, List<String>> RELATED_SKILLS = new HashMap<>();
    static {
        RELATED_SKILLS.put("Video Editing",     List.of("Content Creation", "Videography", "Photography", "Motion Graphics"));
        RELATED_SKILLS.put("Photography",       List.of("Videography", "Video Editing", "Graphic Design"));
        RELATED_SKILLS.put("Videography",       List.of("Video Editing", "Photography", "Cinematography"));
        RELATED_SKILLS.put("Java",              List.of("Python", "C++", "JavaScript", "SQL", "Data Structures"));
        RELATED_SKILLS.put("Python",            List.of("Java", "Machine Learning", "Data Science", "C++"));
        RELATED_SKILLS.put("JavaScript",        List.of("Web Development", "UI/UX Design", "Java"));
        RELATED_SKILLS.put("Web Development",   List.of("JavaScript", "UI/UX Design", "Java"));
        RELATED_SKILLS.put("Machine Learning",  List.of("Data Science", "Python", "Mathematics"));
        RELATED_SKILLS.put("Graphic Design",    List.of("UI/UX Design", "Motion Graphics", "Photography"));
        RELATED_SKILLS.put("Digital Marketing", List.of("Content Creation", "SEO", "Public Speaking"));
        RELATED_SKILLS.put("Guitar",            List.of("Piano", "Music Production", "Singing"));
        RELATED_SKILLS.put("Piano",             List.of("Guitar", "Music Production"));
        RELATED_SKILLS.put("Content Creation",  List.of("Digital Marketing", "Video Editing", "Videography"));
    }

    public List<MatchResult> findMatches(Student current, List<Student> allStudents) {
        List<MatchResult> results = new ArrayList<>();
        if (current == null || current.getTeachSkills().isEmpty()) {
            return results;
        }

        List<Skill> myTeach = current.getTeachSkills();
        List<Skill> myLearn = current.getLearnSkills();

        Set<String> myTeachNames = myTeach.stream()
                .map(s -> s.getSkillName().toLowerCase())
                .collect(Collectors.toSet());
        Set<String> myLearnNames = myLearn.stream()
                .map(s -> s.getSkillName().toLowerCase())
                .collect(Collectors.toSet());

        for (Student other : allStudents) {
            if (other.getId() == current.getId()) {
                continue; // Prevent self-matching
            }

            List<Skill> otherTeach = other.getTeachSkills();
            List<Skill> otherLearn = other.getLearnSkills();
            if (otherTeach.isEmpty()) continue;

            Set<String> otherTeachNames = otherTeach.stream()
                    .map(s -> s.getSkillName().toLowerCase())
                    .collect(Collectors.toSet());
            Set<String> otherLearnNames = otherLearn.stream()
                    .map(s -> s.getSkillName().toLowerCase())
                    .collect(Collectors.toSet());

            Set<String> theyTeachILearn = new HashSet<>(otherTeachNames);
            theyTeachILearn.retainAll(myLearnNames);

            Set<String> iTeachTheyLearn = new HashSet<>(myTeachNames);
            iTeachTheyLearn.retainAll(otherLearnNames);

            // 1. Reciprocal (mutual 2-way exchange)
            if (!theyTeachILearn.isEmpty() && !iTeachTheyLearn.isEmpty()) {
                String reqName = theyTeachILearn.iterator().next();
                String offName = iTeachTheyLearn.iterator().next();
                Skill reqSkill = findSkillByName(otherTeach, reqName, otherTeach.get(0));
                Skill offSkill = findSkillByName(myTeach, offName, myTeach.get(0));
                int score = computePairCompatibilityScore(current, other);

                results.add(new MatchResult(
                        other, offSkill, reqSkill, MatchType.RECIPROCAL, score,
                        "Mutual 2-way exchange: You teach " + offSkill.getSkillName()
                                + ", they teach " + reqSkill.getSkillName()));
                continue;
            }

            // 2. Partial match (they teach what you want to learn)
            if (!theyTeachILearn.isEmpty()) {
                String reqName = theyTeachILearn.iterator().next();
                Skill reqSkill = findSkillByName(otherTeach, reqName, otherTeach.get(0));
                Skill offSkill = myTeach.get(0);
                int score = computePairCompatibilityScore(current, other);

                results.add(new MatchResult(
                        other, offSkill, reqSkill, MatchType.PARTIAL, score,
                        "They can teach you " + reqSkill.getSkillName()));
                continue;
            }

            // 3. Alternative match (related skill recommendation)
            for (Skill learn : myLearn) {
                List<String> related = RELATED_SKILLS.getOrDefault(learn.getSkillName(), Collections.emptyList());
                boolean matched = false;
                for (String rel : related) {
                    if (otherTeachNames.contains(rel.toLowerCase())) {
                        Skill reqSkill = findSkillByName(otherTeach, rel, null);
                        if (reqSkill != null) {
                            Skill offSkill = myTeach.get(0);
                            results.add(new MatchResult(
                                    other, offSkill, reqSkill, MatchType.ALTERNATIVE, 35,
                                    reqSkill.getSkillName() + " (related to your interest: " + learn.getSkillName() + ")"));
                            matched = true;
                            break;
                        }
                    }
                }
                if (matched) break;
            }
        }

        results.sort(Comparator
                .comparingInt((MatchResult m) -> m.getMatchType().ordinal())
                .thenComparingInt(m -> -m.getCompatibilityScore())
                .thenComparingDouble(m -> -m.getPartner().getAvgRating()));

        return results;
    }

    /**
     * Checks whether a proposed exchange between two students is valid and compatible.
     */
    public void validateExchangeEligibility(Student sender, Student receiver, Skill offered, Skill requested)
            throws ExchangeNotAllowedException {
        if (sender == null || receiver == null) {
            throw new ExchangeNotAllowedException("Both sender and receiver must exist.");
        }
        if (sender.getId() == receiver.getId()) {
            throw new ExchangeNotAllowedException("Self-exchange is not allowed: you cannot exchange skills with yourself.");
        }
        if (offered == null || !sender.teaches(offered.getSkillName())) {
            throw new ExchangeNotAllowedException(
                    sender.getName() + " does not offer '" + (offered != null ? offered.getSkillName() : "null") + "'.");
        }
        if (requested == null || !receiver.teaches(requested.getSkillName())) {
            throw new ExchangeNotAllowedException(
                    receiver.getName() + " does not teach '" + (requested != null ? requested.getSkillName() : "null") + "'.");
        }
    }

    /**
     * Computes a 0-100 compatibility score between two students.
     */
    public int computePairCompatibilityScore(Student a, Student b) {
        if (a == null || b == null || a.getId() == b.getId()) return 0;

        long aOffersToB = a.getTeachSkills().stream()
                .filter(s -> b.wantsToLearn(s.getSkillName()))
                .count();
        long bOffersToA = b.getTeachSkills().stream()
                .filter(s -> a.wantsToLearn(s.getSkillName()))
                .count();

        int score = 0;
        if (aOffersToB > 0 && bOffersToA > 0) {
            score = 80 + (int) Math.min(15, (aOffersToB + bOffersToA - 2) * 5);
        } else if (bOffersToA > 0) {
            score = 55 + (int) Math.min(15, (bOffersToA - 1) * 5);
        } else if (aOffersToB > 0) {
            score = 45;
        }
        if (score > 0 && b.getAvgRating() >= 4.5) {
            score = Math.min(100, score + 5);
        }
        return score;
    }

    /**
     * Multidimensional Array Demo 1:
     * Builds an N x N student-to-student skill compatibility score matrix (int[][]).
     */
    public int[][] buildCompatibilityMatrix(List<Student> students) {
        int n = students.size();
        int[][] matrix = new int[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                matrix[i][j] = (i == j) ? 0 : computePairCompatibilityScore(students.get(i), students.get(j));
            }
        }
        return matrix;
    }

    /**
     * Multidimensional Array Demo 2:
     * Builds an N x 3 skill-rating profile matrix (double[][]):
     * Column 0 = Teach Skill Count, Column 1 = Learn Skill Count, Column 2 = Average Rating.
     */
    public double[][] buildSkillRatingMatrix(List<Student> students) {
        int n = students.size();
        double[][] matrix = new double[n][3];
        for (int i = 0; i < n; i++) {
            Student s = students.get(i);
            matrix[i][0] = s.getTeachSkills().size();
            matrix[i][1] = s.getLearnSkills().size();
            matrix[i][2] = s.getAvgRating();
        }
        return matrix;
    }

    private Skill findSkillByName(List<Skill> skills, String name, Skill fallback) {
        return skills.stream()
                .filter(s -> s.getSkillName().equalsIgnoreCase(name))
                .findFirst()
                .orElse(fallback);
    }
}
