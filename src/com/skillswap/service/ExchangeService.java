package com.skillswap.service;

import com.skillswap.enums.RequestStatus;
import com.skillswap.enums.SessionStatus;
import com.skillswap.exception.ExchangeNotAllowedException;
import com.skillswap.exception.InvalidRequestException;
import com.skillswap.model.ExchangeRequest;
import com.skillswap.model.ExchangeSession;
import com.skillswap.model.Skill;
import com.skillswap.model.Student;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Manages Exchange Requests and Exchange Sessions.
 * Demonstrates:
 * - LinkedList<ExchangeRequest> for request history (with ListIterator bidirectional traversal)
 * - Queue<ExchangeRequest> for FIFO incoming request processing
 * - Deque<ExchangeRequest> for double-ended urgent/standard request handling
 * - PriorityQueue<ExchangeRequest> for priority-ranked request processing
 * - ArrayList<ExchangeSession> for active & historical exchange sessions
 * - Iterator for safe collection modification
 */
public class ExchangeService {

    private final ArrayList<ExchangeRequest> allRequests = new ArrayList<>();
    private final LinkedList<ExchangeRequest> requestHistory = new LinkedList<>();
    private final Queue<ExchangeRequest> pendingQueue = new LinkedList<>();
    private final Deque<ExchangeRequest> requestDeque = new ArrayDeque<>();
    private final PriorityQueue<ExchangeRequest> priorityQueue = new PriorityQueue<>();
    private final ArrayList<ExchangeSession> sessions = new ArrayList<>();

    private long nextRequestId = 1;
    private long nextSessionId = 1;

    private final MatchingService matchingService;

    public ExchangeService(MatchingService matchingService) {
        this.matchingService = matchingService;
    }

    public synchronized ExchangeRequest sendRequest(Student sender, Student receiver,
                                                    Skill offered, Skill requested, String message)
            throws InvalidRequestException, ExchangeNotAllowedException {

        matchingService.validateExchangeEligibility(sender, receiver, offered, requested);

        for (ExchangeRequest existing : allRequests) {
            if (existing.getSender().getId() == sender.getId()
                    && existing.getReceiver().getId() == receiver.getId()
                    && existing.getStatus() == RequestStatus.PENDING) {
                throw new InvalidRequestException("A pending exchange request already exists for " + receiver.getName() + ".");
            }
        }

        // Priority 2 if mutual reciprocal barter, else 1
        boolean mutual = receiver.wantsToLearn(offered.getSkillName());
        int priority = mutual ? 2 : 1;

        ExchangeRequest req = new ExchangeRequest(nextRequestId++, sender, receiver, offered, requested, message, priority);
        addRequestToCollections(req);
        return req;
    }

    public synchronized void addSeededRequest(ExchangeRequest req) {
        if (req.getId() <= 0) {
            req.setId(nextRequestId++);
        } else if (req.getId() >= nextRequestId) {
            nextRequestId = req.getId() + 1;
        }
        addRequestToCollections(req);
    }

    private void addRequestToCollections(ExchangeRequest req) {
        allRequests.add(req);
        requestHistory.addLast(req);
        if (req.getStatus() == RequestStatus.PENDING) {
            pendingQueue.offer(req);
            priorityQueue.offer(req);
            if (req.getPriorityLevel() > 1) {
                requestDeque.addFirst(req); // Reciprocal priority goes to front
            } else {
                requestDeque.addLast(req);  // Standard requests go to back
            }
        }
    }

    public synchronized ExchangeSession acceptRequest(long reqId, Student receiver) throws InvalidRequestException {
        ExchangeRequest r = findRequestOrThrow(reqId);
        if (r.getReceiver().getId() != receiver.getId()) {
            throw new InvalidRequestException("Only the receiver can accept this request.");
        }
        if (r.getStatus() != RequestStatus.PENDING) {
            throw new InvalidRequestException("Request #" + reqId + " is not in PENDING status.");
        }
        r.setStatus(RequestStatus.ACCEPTED);
        removeFromPendingQueues(reqId);

        // Automatically create an ExchangeSession when request is accepted
        ExchangeSession session = createSessionForAcceptedRequest(
                r,
                r.getOfferedSkill().getSkillName() + " <-> " + r.getRequestedSkill().getSkillName() + " Knowledge Swap",
                "This Weekend 10:00 AM",
                60,
                "Campus Library / Google Meet",
                "Auto-created upon request acceptance."
        );
        return session;
    }

    public synchronized void rejectRequest(long reqId, Student receiver) throws InvalidRequestException {
        ExchangeRequest r = findRequestOrThrow(reqId);
        if (r.getReceiver().getId() != receiver.getId()) {
            throw new InvalidRequestException("Only the receiver can reject this request.");
        }
        if (r.getStatus() != RequestStatus.PENDING) {
            throw new InvalidRequestException("Request #" + reqId + " is not in PENDING status.");
        }
        r.setStatus(RequestStatus.REJECTED);
        removeFromPendingQueues(reqId);
    }

    public synchronized void cancelRequest(long reqId, Student sender) throws InvalidRequestException {
        ExchangeRequest r = findRequestOrThrow(reqId);
        if (r.getSender().getId() != sender.getId()) {
            throw new InvalidRequestException("Only the sender can cancel this request.");
        }
        if (r.getStatus() != RequestStatus.PENDING) {
            throw new InvalidRequestException("Only PENDING requests can be cancelled.");
        }
        r.setStatus(RequestStatus.CANCELLED);
        removeFromPendingQueues(reqId);
    }

    public synchronized void completeRequest(long reqId, Student participant) throws InvalidRequestException {
        ExchangeRequest r = findRequestOrThrow(reqId);
        if (r.getSender().getId() != participant.getId() && r.getReceiver().getId() != participant.getId()) {
            throw new InvalidRequestException("You are not a participant in exchange request #" + reqId);
        }
        if (r.getStatus() != RequestStatus.ACCEPTED) {
            throw new InvalidRequestException("Only ACCEPTED exchanges can be marked COMPLETED.");
        }
        r.setStatus(RequestStatus.COMPLETED);
        for (ExchangeSession s : sessions) {
            if (s.getExchangeRequestId() == reqId && s.getStatus() != SessionStatus.COMPLETED) {
                s.setStatus(SessionStatus.COMPLETED);
            }
        }
    }

    // ── Session Management ───────────────────────────────────────────────

    public synchronized ExchangeSession createSessionForAcceptedRequest(
            ExchangeRequest req, String topic, String scheduledTime,
            int durationMinutes, String meetingMode, String notes) throws InvalidRequestException {

        if (req.getStatus() != RequestStatus.ACCEPTED && req.getStatus() != RequestStatus.COMPLETED) {
            throw new InvalidRequestException("Session can only be created for ACCEPTED exchanges.");
        }
        for (ExchangeSession existing : sessions) {
            if (existing.getExchangeRequestId() == req.getId()) {
                existing.setTopic(topic);
                existing.setScheduledTime(scheduledTime);
                existing.setDurationMinutes(durationMinutes);
                existing.setMeetingMode(meetingMode);
                if (notes != null && !notes.isBlank()) existing.setNotes(notes);
                return existing;
            }
        }
        ExchangeSession session = new ExchangeSession(
                nextSessionId++,
                req.getId(),
                req.getSender(),
                req.getReceiver(),
                req.getOfferedSkill(),
                topic,
                scheduledTime,
                durationMinutes,
                meetingMode,
                notes
        );
        sessions.add(session);
        return session;
    }

    public synchronized void addSeededSession(ExchangeSession session) {
        if (session.getId() <= 0) {
            session.setId(nextSessionId++);
        } else if (session.getId() >= nextSessionId) {
            nextSessionId = session.getId() + 1;
        }
        sessions.add(session);
    }

    public synchronized ExchangeSession updateSessionDetails(long sessionId, Student participant,
                                                             String topic, String scheduledTime,
                                                             int durationMinutes, String mode, String notes)
            throws InvalidRequestException {
        ExchangeSession s = findSessionOrThrow(sessionId);
        ensureSessionParticipant(s, participant);
        if (topic != null && !topic.isBlank()) s.setTopic(topic.trim());
        if (scheduledTime != null && !scheduledTime.isBlank()) s.setScheduledTime(scheduledTime.trim());
        if (durationMinutes > 0) s.setDurationMinutes(durationMinutes);
        if (mode != null && !mode.isBlank()) s.setMeetingMode(mode.trim());
        if (notes != null && !notes.isBlank()) s.setNotes(notes.trim());
        return s;
    }

    public synchronized ExchangeSession updateSessionStatus(long sessionId, Student participant,
                                                            SessionStatus newStatus, String completionNotes)
            throws InvalidRequestException {
        ExchangeSession s = findSessionOrThrow(sessionId);
        ensureSessionParticipant(s, participant);

        s.setStatus(newStatus);
        if (completionNotes != null && !completionNotes.isBlank()) {
            s.setNotes(completionNotes.trim());
        }
        if (newStatus == SessionStatus.COMPLETED) {
            ExchangeRequest linked = findRequestById(s.getExchangeRequestId());
            if (linked != null && linked.getStatus() == RequestStatus.ACCEPTED) {
                linked.setStatus(RequestStatus.COMPLETED);
            }
        }
        return s;
    }

    private void ensureSessionParticipant(ExchangeSession s, Student participant) throws InvalidRequestException {
        if (participant == null) return; // Admin override allowed when participant is null
        if (s.getMentor().getId() != participant.getId() && s.getLearner().getId() != participant.getId()) {
            throw new InvalidRequestException("You are not a participant in session #" + s.getId());
        }
    }

    // ── Queue, Deque, PriorityQueue & ListIterator Helpers ───────────────

    public synchronized Optional<ExchangeRequest> peekHighestPriorityPending() {
        return Optional.ofNullable(priorityQueue.peek());
    }

    public synchronized Optional<ExchangeRequest> pollNextFromQueue() {
        ExchangeRequest next = pendingQueue.poll();
        if (next != null) {
            priorityQueue.remove(next);
            requestDeque.remove(next);
        }
        return Optional.ofNullable(next);
    }

    public synchronized List<ExchangeRequest> getPriorityOrderedPendingRequests() {
        PriorityQueue<ExchangeRequest> copy = new PriorityQueue<>(priorityQueue);
        List<ExchangeRequest> ordered = new ArrayList<>();
        while (!copy.isEmpty()) {
            ordered.add(copy.poll());
        }
        return ordered;
    }

    public synchronized List<ExchangeRequest> getDequeSnapshot() {
        return new ArrayList<>(requestDeque);
    }

    /**
     * Uses ListIterator to read request history from newest to oldest.
     */
    public synchronized List<ExchangeRequest> getHistoryNewestFirst() {
        List<ExchangeRequest> reversed = new ArrayList<>();
        ListIterator<ExchangeRequest> it = requestHistory.listIterator(requestHistory.size());
        while (it.hasPrevious()) {
            reversed.add(it.previous());
        }
        return reversed;
    }

    /**
     * Uses Iterator to safely purge CANCELLED requests from pending queues.
     */
    public synchronized int purgeCancelledFromHistory() {
        int removed = 0;
        Iterator<ExchangeRequest> it = requestHistory.iterator();
        while (it.hasNext()) {
            if (it.next().getStatus() == RequestStatus.CANCELLED) {
                it.remove();
                removed++;
            }
        }
        return removed;
    }

    private void removeFromPendingQueues(long reqId) {
        pendingQueue.removeIf(r -> r.getId() == reqId);
        priorityQueue.removeIf(r -> r.getId() == reqId);
        requestDeque.removeIf(r -> r.getId() == reqId);
    }

    // ── Queries ──────────────────────────────────────────────────────────

    public synchronized ExchangeRequest findRequestById(long id) {
        return allRequests.stream().filter(r -> r.getId() == id).findFirst().orElse(null);
    }

    private ExchangeRequest findRequestOrThrow(long id) throws InvalidRequestException {
        ExchangeRequest r = findRequestById(id);
        if (r == null) throw new InvalidRequestException("Exchange request not found: #" + id);
        return r;
    }

    public synchronized ExchangeSession findSessionOrThrow(long id) throws InvalidRequestException {
        return sessions.stream()
                .filter(s -> s.getId() == id)
                .findFirst()
                .orElseThrow(() -> new InvalidRequestException("Exchange session not found: #" + id));
    }

    public synchronized List<ExchangeRequest> getReceivedRequests(Student s) {
        return allRequests.stream()
                .filter(r -> r.getReceiver().getId() == s.getId())
                .collect(Collectors.toList());
    }

    public synchronized List<ExchangeRequest> getSentRequests(Student s) {
        return allRequests.stream()
                .filter(r -> r.getSender().getId() == s.getId())
                .collect(Collectors.toList());
    }

    public synchronized List<ExchangeRequest> getCompletedRequestsFor(Student s) {
        return allRequests.stream()
                .filter(r -> r.getStatus() == RequestStatus.COMPLETED
                        && (r.getSender().getId() == s.getId() || r.getReceiver().getId() == s.getId()))
                .collect(Collectors.toList());
    }

    public synchronized List<ExchangeRequest> getPendingRequestsFor(Student s) {
        return allRequests.stream()
                .filter(r -> r.getStatus() == RequestStatus.PENDING && r.getReceiver().getId() == s.getId())
                .collect(Collectors.toList());
    }

    public synchronized List<ExchangeSession> getSessionsForStudent(Student s) {
        return sessions.stream()
                .filter(sess -> sess.getMentor().getId() == s.getId() || sess.getLearner().getId() == s.getId())
                .collect(Collectors.toList());
    }

    public synchronized List<ExchangeRequest> getAllRequests() {
        return Collections.unmodifiableList(new ArrayList<>(allRequests));
    }

    public synchronized List<ExchangeSession> getAllSessions() {
        return Collections.unmodifiableList(new ArrayList<>(sessions));
    }

    public synchronized void removeRequestsForStudent(long studentNumericId) {
        allRequests.removeIf(r -> r.getSender().getId() == studentNumericId || r.getReceiver().getId() == studentNumericId);
        requestHistory.removeIf(r -> r.getSender().getId() == studentNumericId || r.getReceiver().getId() == studentNumericId);
        pendingQueue.removeIf(r -> r.getSender().getId() == studentNumericId || r.getReceiver().getId() == studentNumericId);
        priorityQueue.removeIf(r -> r.getSender().getId() == studentNumericId || r.getReceiver().getId() == studentNumericId);
        requestDeque.removeIf(r -> r.getSender().getId() == studentNumericId || r.getReceiver().getId() == studentNumericId);
        sessions.removeIf(s -> s.getMentor().getId() == studentNumericId || s.getLearner().getId() == studentNumericId);
    }
}

