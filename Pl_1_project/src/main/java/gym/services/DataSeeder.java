package gym.services;

import gym.models.PaymentMethod;
import gym.models.Role;
import gym.models.Subscription;
import gym.models.SubscriptionStatus;
import gym.models.Trainer;
import gym.models.User;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class DataSeeder {
    private DataSeeder() { }

    public static void seed(AuthService auth, PeopleService people, PlanService plans,
                            MembershipService memberships, ScheduleService schedule) throws IOException {
        auth.ensureDefaultAdmin();
        if (people.listMembers().isEmpty()) {
            people.addMember("anwar elsadat", "anwar@example.com", "555-0101");
            people.addMember("hosny moubark", "hosny@example.com", "555-0102");
            people.addMember("yara hatem", "yara@example.com", "555-0103");
        }
        if (people.listTrainers().isEmpty()) {
            people.addTrainer("youssef ahmed", "youssef@gym.local", "555-0201", "Strength");
            people.addTrainer("big ramy", "bigramy@gym.local", "555-0202", "Yoga");
        }
        if (plans.listPlans().isEmpty()) {
            plans.addPlan("Monthly", new BigDecimal("1000.00"), 30);
            plans.addPlan("Quarterly", new BigDecimal("2999.99"), 90);
            plans.addPlan("Annual", new BigDecimal("10000.00"), 365);
        }

        List<User> users = auth.listUsers();
        if (users.stream().noneMatch(user -> user.getUserId().equalsIgnoreCase("staff"))) {
            auth.createUser("staff", Role.STAFF, null, "Gym Staff", "staff@gym.local",
                    "555-0001", "staff1234");
        }
        String memberId = people.listMembers().get(0).getMemberId();
        if (auth.listUsers().stream().noneMatch(user -> user.getUserId().equalsIgnoreCase("member"))) {
            auth.createUser("member", Role.MEMBER, memberId, people.listMembers().get(0).getName(),
                    people.listMembers().get(0).getEmail(), people.listMembers().get(0).getPhone(), "member123");
        }

        if (memberships.listSubscriptions().isEmpty()) {
            List<String> planIds = plans.listPlans().stream().map(plan -> plan.getPlanId()).toList();
            List<String> memberIds = people.listMembers().stream().map(member -> member.getMemberId()).toList();
            memberships.register(memberIds.get(0), planIds.get(0), PaymentMethod.CARD);
            memberships.register(memberIds.get(1), planIds.get(Math.min(1, planIds.size() - 1)), PaymentMethod.CASH);
        }

        if (schedule.listSessions().isEmpty() && people.listTrainers().size() > 0) {
            List<Subscription> active = memberships.listSubscriptions().stream()
                    .filter(subscription -> subscription.getStatus() == SubscriptionStatus.ACTIVE).toList();
            List<Trainer> trainers = people.listTrainers();
            LocalDateTime firstStart = LocalDate.now().plusDays(1).atTime(9, 0);
            if (!active.isEmpty()) {
                schedule.book(active.get(0).getMemberId(), trainers.get(0).getTrainerId(), firstStart,
                        firstStart.plusHours(1));
            }
            if (active.size() > 1 && trainers.size() > 1) {
                LocalDateTime secondStart = LocalDate.now().plusDays(1).atTime(11, 0);
                schedule.book(active.get(1).getMemberId(), trainers.get(1).getTrainerId(), secondStart,
                        secondStart.plusHours(1));
            }
        }
    }
}
