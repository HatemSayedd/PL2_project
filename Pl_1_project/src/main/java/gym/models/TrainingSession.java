package gym.models;

import java.io.Serializable;
import java.time.LocalDateTime;

public final class TrainingSession implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String sessionId;
    private final String memberId;
    private String trainerId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private SessionStatus status;

    public TrainingSession(String sessionId, String memberId, String trainerId,
                           LocalDateTime startTime, LocalDateTime endTime, SessionStatus status) {
        this.sessionId = required(sessionId, "Session ID");
        this.memberId = required(memberId, "Member ID");
        this.trainerId = required(trainerId, "Trainer ID");
        reschedule(startTime, endTime);
        this.status = java.util.Objects.requireNonNull(status, "Session status is required.");
    }

    private static String required(String value, String label) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(label + " is required.");
        return value.trim();
    }

    public String getSessionId() { return sessionId; }
    public String getMemberId() { return memberId; }
    public String getTrainerId() { return trainerId; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public SessionStatus getStatus() { return status; }

    public void reschedule(LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            throw new IllegalArgumentException("Session end time must be after its start time.");
        }
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public void reschedule(String trainerId, LocalDateTime startTime, LocalDateTime endTime) {
        if (trainerId == null || trainerId.isBlank()) throw new IllegalArgumentException("Trainer ID is required.");
        reschedule(startTime, endTime);
        this.trainerId = trainerId.trim();
    }

    public void cancel() { status = SessionStatus.CANCELLED; }

    @Override
    public String toString() {
        return sessionId + " | member " + memberId + " | trainer " + trainerId + " | "
                + startTime + " to " + endTime + " | " + status;
    }
}
