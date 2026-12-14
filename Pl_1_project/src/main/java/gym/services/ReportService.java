package gym.services;

import gym.models.Payment;
import gym.models.SessionStatus;
import gym.models.Subscription;
import gym.models.SubscriptionStatus;
import gym.models.Trainer;
import gym.models.TrainingSession;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.Map;
import java.util.stream.Collectors;

public final class ReportService {
    private final MembershipService membershipService;
    private final PaymentService paymentService;
    private final ScheduleService scheduleService;
    private final PeopleService peopleService;

    public ReportService(MembershipService membershipService, PaymentService paymentService,
                         ScheduleService scheduleService, PeopleService peopleService) {
        this.membershipService = membershipService;
        this.paymentService = paymentService;
        this.scheduleService = scheduleService;
        this.peopleService = peopleService;
    }

    public String membershipReport() throws IOException {
        Map<SubscriptionStatus, Long> counts = membershipService.listSubscriptions().stream()
                .collect(Collectors.groupingBy(Subscription::getStatus, Collectors.counting()));
        StringBuilder report = new StringBuilder("MEMBERSHIP REPORT\n-----------------\n");
        for (SubscriptionStatus status : SubscriptionStatus.values()) {
            report.append(String.format("%-10s %d%n", status, counts.getOrDefault(status, 0L)));
        }
        return report.toString();
    }

    public String paymentReport(LocalDate from, LocalDate to) {
        var matches = paymentService.paymentsBetween(from, to);
        StringBuilder report = new StringBuilder("PAYMENT REPORT: ").append(from).append(" through ").append(to)
                .append("\n-----------------\n");
        if (matches.isEmpty()) report.append("No payments found.\n");
        for (Payment payment : matches) report.append(payment).append(System.lineSeparator());
        report.append("Total: ").append(matches.stream().map(Payment::getAmount)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add).toPlainString()).append('\n');
        return report.toString();
    }

    public String sessionsByTrainerReport() {
        Map<String, Long> counts = scheduleService.listSessions().stream()
                .filter(session -> session.getStatus() == SessionStatus.BOOKED)
                .collect(Collectors.groupingBy(TrainingSession::getTrainerId, Collectors.counting()));
        StringBuilder report = new StringBuilder("BOOKED SESSIONS BY TRAINER\n--------------------------\n");
        peopleService.listTrainers().stream().sorted(Comparator.comparing(Trainer::getName)).forEach(trainer ->
                report.append(String.format("%-24s %-12s %d%n", trainer.getName(), trainer.getTrainerId(),
                        counts.getOrDefault(trainer.getTrainerId(), 0L))));
        return report.toString();
    }
}
