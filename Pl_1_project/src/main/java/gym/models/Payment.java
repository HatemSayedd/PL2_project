package gym.models;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class Payment implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String paymentId;
    private final String memberId;
    private final String subscriptionId;
    private final BigDecimal amount;
    private final PaymentMethod method;
    private final LocalDateTime paidAt;

    public Payment(String paymentId, String memberId, String subscriptionId, BigDecimal amount,
                   PaymentMethod method, LocalDateTime paidAt) {
        this.paymentId = required(paymentId, "Payment ID");
        this.memberId = required(memberId, "Member ID");
        this.subscriptionId = required(subscriptionId, "Subscription ID");
        if (amount == null || amount.signum() <= 0) throw new IllegalArgumentException("Payment amount must be positive.");
        this.amount = amount;
        this.method = java.util.Objects.requireNonNull(method, "Payment method is required.");
        this.paidAt = java.util.Objects.requireNonNull(paidAt, "Payment date is required.");
    }

    private static String required(String value, String label) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(label + " is required.");
        return value.trim();
    }

    public String getPaymentId() { return paymentId; }
    public String getMemberId() { return memberId; }
    public String getSubscriptionId() { return subscriptionId; }
    public BigDecimal getAmount() { return amount; }
    public PaymentMethod getMethod() { return method; }
    public LocalDateTime getPaidAt() { return paidAt; }

    @Override
    public String toString() {
        return paymentId + " | member " + memberId + " | subscription " + subscriptionId + " | "
                + amount.toPlainString() + " | " + method + " | " + paidAt;
    }
}
