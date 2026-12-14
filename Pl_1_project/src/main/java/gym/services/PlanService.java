package gym.services;

import gym.models.MembershipPlan;
import gym.storage.FileRepository;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

public final class PlanService {
    private final FileRepository<MembershipPlan> repository;
    private final List<MembershipPlan> plans;

    public PlanService(FileRepository<MembershipPlan> repository) throws IOException {
        this.repository = repository;
        this.plans = repository.load();
    }

    public List<MembershipPlan> listPlans() { return List.copyOf(plans); }

    public MembershipPlan requirePlan(String id) {
        return plans.stream().filter(plan -> plan.getPlanId().equalsIgnoreCase(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Membership plan not found: " + id));
    }

    public MembershipPlan addPlan(String name, BigDecimal price, int durationInDays) throws IOException {
        MembershipPlan plan = new MembershipPlan(Ids.create("PLAN"), name, price, durationInDays);
        plans.add(plan);
        repository.save(plans);
        return plan;
    }

    public void updatePlan(String id, String name, BigDecimal price, int durationInDays) throws IOException {
        requirePlan(id).update(name, price, durationInDays);
        repository.save(plans);
    }
}
