package gym.services;

import gym.models.SessionStatus;
import gym.models.TrainingSession;
import gym.storage.FileRepository;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

public final class ScheduleService {
    private final FileRepository<TrainingSession> repository;
    private final List<TrainingSession> sessions;
    private final PeopleService peopleService;
    private final MembershipService membershipService;

    public ScheduleService(FileRepository<TrainingSession> repository, PeopleService peopleService,
                           MembershipService membershipService) throws IOException {
        this.repository = repository;
        this.peopleService = peopleService;
        this.membershipService = membershipService;
        this.sessions = repository.load();
    }

    public List<TrainingSession> listSessions() { return List.copyOf(sessions); }

    public TrainingSession book(String memberId, String trainerId, LocalDateTime start, LocalDateTime end)
            throws IOException {
        peopleService.requireMember(memberId);
        peopleService.requireTrainer(trainerId);
        validateBooking(memberId, trainerId, start, end, null);
        TrainingSession session = new TrainingSession(Ids.create("SES"), memberId, trainerId, start, end,
                SessionStatus.BOOKED);
        sessions.add(session);
        repository.save(sessions);
        return session;
    }

    public void reschedule(String sessionId, String trainerId, LocalDateTime start, LocalDateTime end)
            throws IOException {
        TrainingSession session = requireSession(sessionId);
        if (session.getStatus() == SessionStatus.CANCELLED) {
            throw new IllegalStateException("Cancelled sessions cannot be rescheduled.");
        }
        peopleService.requireTrainer(trainerId);
        validateBooking(session.getMemberId(), trainerId, start, end, sessionId);
        session.reschedule(trainerId, start, end);
        repository.save(sessions);
    }

    public void cancel(String sessionId) throws IOException {
        TrainingSession session = requireSession(sessionId);
        session.cancel();
        repository.save(sessions);
    }

    public boolean hasUpcomingMemberSession(String memberId) {
        LocalDateTime now = LocalDateTime.now();
        return sessions.stream().anyMatch(session -> session.getMemberId().equalsIgnoreCase(memberId)
                && session.getStatus() != SessionStatus.CANCELLED && session.getStartTime().isAfter(now));
    }

    public boolean hasUpcomingTrainerSession(String trainerId) {
        LocalDateTime now = LocalDateTime.now();
        return sessions.stream().anyMatch(session -> session.getTrainerId().equalsIgnoreCase(trainerId)
                && session.getStatus() != SessionStatus.CANCELLED && session.getStartTime().isAfter(now));
    }

    public List<TrainingSession> sessionsForMember(String memberId) {
        return sessions.stream().filter(session -> session.getMemberId().equalsIgnoreCase(memberId)).toList();
    }

    private void validateBooking(String memberId, String trainerId, LocalDateTime start, LocalDateTime end,
                                 String excludedSessionId) throws IOException {
        if (start == null || end == null || !start.isBefore(end)) {
            throw new IllegalArgumentException("Session end time must be after its start time.");
        }
        if (!start.isAfter(LocalDateTime.now())) throw new IllegalArgumentException("Sessions must be scheduled in the future.");
        if (!membershipService.hasActiveMembership(memberId)) {
            throw new IllegalStateException("An active membership is required to book a session.");
        }
        boolean conflict = sessions.stream().anyMatch(existing ->
                existing.getStatus() != SessionStatus.CANCELLED
                        && existing.getTrainerId().equalsIgnoreCase(trainerId)
                        && !existing.getSessionId().equalsIgnoreCase(excludedSessionId == null ? "" : excludedSessionId)
                        && start.isBefore(existing.getEndTime()) && end.isAfter(existing.getStartTime()));
        if (conflict) throw new IllegalStateException("Trainer already has an overlapping session.");
    }

    private TrainingSession requireSession(String id) {
        return sessions.stream().filter(session -> session.getSessionId().equalsIgnoreCase(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Training session not found: " + id));
    }
}
