package gym.services;

import gym.models.MembershipPlan;
import gym.models.PaymentMethod;
import gym.models.Subscription;
import gym.models.SubscriptionStatus;
import gym.storage.FileRepository;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

public final class MembershipService {
    private final FileRepository<Subscription> repository;
    private final List<Subscription> subscriptions;
    private final PeopleService peopleService;
    private final PlanService planService;
    private final PaymentService paymentService;

    public MembershipService(FileRepository<Subscription> repository, PeopleService peopleService,
                             PlanService planService, PaymentService paymentService) throws IOException {
        this.repository = repository;
        this.peopleService = peopleService;
        this.planService = planService;
        this.paymentService = paymentService;
        this.subscriptions = repository.load();
        updateExpiredStatuses();
    }

    public List<Subscription> listSubscriptions() throws IOException {
        updateExpiredStatuses();
        return List.copyOf(subscriptions);
    }

    public boolean hasActiveMembership(String memberId) throws IOException {
        updateExpiredStatuses();
        return subscriptions.stream().anyMatch(subscription -> subscription.getMemberId().equalsIgnoreCase(memberId)
                && subscription.getStatus() == SubscriptionStatus.ACTIVE);
    }

    public List<Subscription> subscriptionsForMember(String memberId) throws IOException {
        updateExpiredStatuses();
        return subscriptions.stream().filter(subscription -> subscription.getMemberId().equalsIgnoreCase(memberId))
                .toList();
    }

    public Subscription register(String memberId, String planId, PaymentMethod method) throws IOException {
        peopleService.requireMember(memberId);
        MembershipPlan plan = planService.requirePlan(planId);
        if (hasActiveMembership(memberId)) {
            throw new IllegalStateException("Member already has an active subscription; renew it instead.");
        }
        LocalDate start = LocalDate.now();
        Subscription subscription = new Subscription(Ids.create("SUB"), memberId, plan.getPlanId(), start,
                start.plusDays(plan.getDurationInDays()), SubscriptionStatus.ACTIVE);
        subscriptions.add(subscription);
        repository.save(subscriptions);
        paymentService.recordPayment(memberId, subscription.getSubscriptionId(), plan.getPrice(), method);
        return subscription;
    }

    public Subscription renew(String subscriptionId, PaymentMethod method) throws IOException {
        Subscription subscription = requireSubscription(subscriptionId);
        if (subscription.getStatus() == SubscriptionStatus.CANCELLED) {
            throw new IllegalStateException("Cancelled subscriptions cannot be renewed.");
        }
        MembershipPlan plan = planService.requirePlan(subscription.getPlanId());
        LocalDate renewalStart = subscription.getEndDate().isBefore(LocalDate.now())
                ? LocalDate.now() : subscription.getEndDate();
        subscription.setEndDate(renewalStart.plusDays(plan.getDurationInDays()));
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        repository.save(subscriptions);
        paymentService.recordPayment(subscription.getMemberId(), subscription.getSubscriptionId(), plan.getPrice(), method);
        return subscription;
    }

    public void cancel(String subscriptionId) throws IOException {
        Subscription subscription = requireSubscription(subscriptionId);
        if (subscription.getStatus() != SubscriptionStatus.CANCELLED) {
            subscription.setStatus(SubscriptionStatus.CANCELLED);
            repository.save(subscriptions);
        }
    }

    public void updateExpiredStatuses() throws IOException {
        boolean changed = false;
        LocalDate today = LocalDate.now();
        for (Subscription subscription : subscriptions) {
            if (subscription.getStatus() == SubscriptionStatus.ACTIVE && today.isAfter(subscription.getEndDate())) {
                subscription.setStatus(SubscriptionStatus.EXPIRED);
                changed = true;
            }
        }
        if (changed) repository.save(subscriptions);
    }

    private Subscription requireSubscription(String id) throws IOException {
        updateExpiredStatuses();
        return subscriptions.stream().filter(subscription -> subscription.getSubscriptionId().equalsIgnoreCase(id))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Subscription not found: " + id));
    }
}
