package gym.models;

import java.io.Serializable;
import java.math.BigDecimal;

public final class MembershipPlan implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String planId;
    private String name;
    private BigDecimal price;
    private int durationInDays;

    public MembershipPlan(String planId, String name, BigDecimal price, int durationInDays) {
        if (planId == null || planId.isBlank()) throw new IllegalArgumentException("Plan ID is required.");
        this.planId = planId.trim();
        update(name, price, durationInDays);
    }

    public String getPlanId() { return planId; }
    public String getName() { return name; }
    public BigDecimal getPrice() { return price; }
    public int getDurationInDays() { return durationInDays; }

    public void update(String name, BigDecimal price, int durationInDays) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Plan name is required.");
        if (price == null || price.signum() <= 0) throw new IllegalArgumentException("Price must be greater than zero.");
        if (durationInDays <= 0) throw new IllegalArgumentException("Duration must be greater than zero.");
        this.name = name.trim();
        this.price = price;
        this.durationInDays = durationInDays;
    }

    @Override
    public String toString() {
        return planId + " | " + name + " | " + price.toPlainString() + " | " + durationInDays + " days";
    }
}
