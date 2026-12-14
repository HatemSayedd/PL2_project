package gym.models;

import java.io.Serializable;
import java.time.LocalDate;

public final class Subscription implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String subscriptionId;
    private final String memberId;
    private final String planId;
    private final LocalDate startDate;
    private LocalDate endDate;
    private SubscriptionStatus status;

    public Subscription(String subscriptionId, String memberId, String planId, LocalDate startDate,
                        LocalDate endDate, SubscriptionStatus status) {
        this.subscriptionId = required(subscriptionId, "Subscription ID");
        this.memberId = required(memberId, "Member ID");
        this.planId = required(planId, "Plan ID");
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("Subscription dates are invalid.");
        }
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = status;
    }

    private static String required(String value, String label) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(label + " is required.");
        return value.trim();
    }

    public String getSubscriptionId() { return subscriptionId; }
    public String getMemberId() { return memberId; }
    public String getPlanId() { return planId; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public SubscriptionStatus getStatus() { return status; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public void setStatus(SubscriptionStatus status) { this.status = status; }

    @Override
    public String toString() {
        return subscriptionId + " | member " + memberId + " | plan " + planId + " | "
                + startDate + " to " + endDate + " | " + status;
    }
}
