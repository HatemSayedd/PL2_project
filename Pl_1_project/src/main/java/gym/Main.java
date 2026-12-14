package gym;

import gym.models.Member;
import gym.models.MembershipPlan;
import gym.models.Payment;
import gym.models.Subscription;
import gym.models.Trainer;
import gym.models.TrainingSession;
import gym.models.User;
import gym.services.AuthService;
import gym.services.DataSeeder;
import gym.services.MembershipService;
import gym.services.PaymentService;
import gym.services.PeopleService;
import gym.services.PlanService;
import gym.services.ReportService;
import gym.services.ScheduleService;
import gym.storage.FileRepository;
import gym.ui.ConsoleApp;
import gym.ui.SwingApp;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Scanner;
import javax.swing.SwingUtilities;

public final class Main {
    private Main() { }

    public static void main(String[] args) throws IOException {
        Path dataDirectory = Arrays.stream(args)
                .filter(value -> value.startsWith("--data="))
                .map(value -> Path.of(value.substring("--data=".length())))
                .findFirst().orElse(Path.of("data"));

        AuthService auth = new AuthService(new FileRepository<>(dataDirectory.resolve("users.dat"), User.class));
        PeopleService people = new PeopleService(
                new FileRepository<>(dataDirectory.resolve("members.dat"), Member.class),
                new FileRepository<>(dataDirectory.resolve("trainers.dat"), Trainer.class));
        PlanService plans = new PlanService(new FileRepository<>(dataDirectory.resolve("plans.dat"), MembershipPlan.class));
        PaymentService payments = new PaymentService(new FileRepository<>(dataDirectory.resolve("payments.dat"), Payment.class));
        MembershipService memberships = new MembershipService(
                new FileRepository<>(dataDirectory.resolve("subscriptions.dat"), Subscription.class),
                people, plans, payments);
        ScheduleService schedule = new ScheduleService(
                new FileRepository<>(dataDirectory.resolve("sessions.dat"), TrainingSession.class),
                people, memberships);
        people.setDeletionChecks(memberships::hasActiveMembership, schedule::hasUpcomingMemberSession,
                schedule::hasUpcomingTrainerSession);
        DataSeeder.seed(auth, people, plans, memberships, schedule);

        ReportService reports = new ReportService(memberships, payments, schedule, people);
        if (Arrays.asList(args).contains("--console")) {
            new ConsoleApp(new Scanner(System.in), auth, people, plans, memberships, payments, schedule, reports).run();
        } else {
            SwingUtilities.invokeLater(() ->
                    new SwingApp(auth, people, plans, memberships, payments, schedule, reports).show());
        }
    }
}
