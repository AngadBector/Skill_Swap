package com.skillswap.service;

import com.skillswap.enums.RequestStatus;
import com.skillswap.exception.ExchangeNotAllowedException;
import com.skillswap.exception.InvalidInputException;
import com.skillswap.exception.InvalidRequestException;
import com.skillswap.model.ExchangeRequest;
import com.skillswap.model.Feedback;
import com.skillswap.model.Student;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Manages feedback submissions, rating validations, and average rating updates.
 */
public class FeedbackService {

    private final ArrayList<Feedback> feedbackList = new ArrayList<>();
    private long nextFeedbackId = 1;

    private final ExchangeService exchangeService;

    public FeedbackService(ExchangeService exchangeService) {
        this.exchangeService = exchangeService;
    }

    public synchronized Feedback submitFeedback(long reqId, Student reviewer, int teachingRating,
                                                int overallRating, String comment)
            throws InvalidRequestException, ExchangeNotAllowedException {

        if (teachingRating < 1 || teachingRating > 5 || overallRating < 1 || overallRating > 5) {
            throw new InvalidInputException("Ratings must be between 1 and 5.");
        }

        ExchangeRequest req = exchangeService.findRequestById(reqId);
        if (req == null) {
            throw new InvalidRequestException("Exchange request #" + reqId + " not found.");
        }
        if (req.getStatus() != RequestStatus.COMPLETED) {
            throw new ExchangeNotAllowedException("Feedback can only be submitted after an exchange is COMPLETED.");
        }
        if (req.getSender().getId() != reviewer.getId() && req.getReceiver().getId() != reviewer.getId()) {
            throw new ExchangeNotAllowedException("You are not part of exchange #" + reqId + ".");
        }
        if (hasReviewed(reqId, reviewer)) {
            throw new InvalidRequestException("You have already submitted feedback for exchange #" + reqId + ".");
        }

        Student target = (req.getSender().getId() == reviewer.getId()) ? req.getReceiver() : req.getSender();
        Feedback fb = new Feedback(
                nextFeedbackId++,
                reqId,
                reviewer,
                target,
                teachingRating,
                overallRating,
                comment != null ? comment.trim() : ""
        );
        feedbackList.add(fb);
        recalculateRating(target);
        return fb;
    }

    public synchronized void addSeededFeedback(Feedback fb) {
        if (fb.getId() <= 0) {
            fb.setId(nextFeedbackId++);
        } else if (fb.getId() >= nextFeedbackId) {
            nextFeedbackId = fb.getId() + 1;
        }
        feedbackList.add(fb);
    }

    private void recalculateRating(Student target) {
        List<Feedback> reviewsForTarget = getReviewsFor(target);
        if (reviewsForTarget.isEmpty()) {
            target.updateRating(0.0, 0);
            return;
        }
        double total = 0.0;
        for (Feedback f : reviewsForTarget) {
            total += f.getAverageScore();
        }
        double rounded = Math.round((total / reviewsForTarget.size()) * 100.0) / 100.0;
        target.updateRating(rounded, reviewsForTarget.size());
    }

    public synchronized List<Feedback> getReviewsFor(Student student) {
        return feedbackList.stream()
                .filter(f -> f.getReviewedStudent().getId() == student.getId())
                .collect(Collectors.toList());
    }

    public synchronized List<Feedback> getReviewsBy(Student reviewer) {
        return feedbackList.stream()
                .filter(f -> f.getReviewer().getId() == reviewer.getId())
                .collect(Collectors.toList());
    }

    public synchronized boolean hasReviewed(long reqId, Student reviewer) {
        return feedbackList.stream()
                .anyMatch(f -> f.getExchangeRequestId() == reqId && f.getReviewer().getId() == reviewer.getId());
    }

    public synchronized List<Feedback> getAllFeedback() {
        return Collections.unmodifiableList(new ArrayList<>(feedbackList));
    }
}

