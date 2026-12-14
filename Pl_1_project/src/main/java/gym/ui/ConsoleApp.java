package gym.ui;

import gym.models.Member;
import gym.models.MembershipPlan;
import gym.models.PaymentMethod;
import gym.models.Role;
import gym.models.Subscription;
import gym.models.Trainer;
import gym.models.TrainingSession;
import gym.models.User;
import gym.services.AuthService;
import gym.services.MembershipService;
import gym.services.PaymentService;
import gym.services.PeopleService;
import gym.services.PlanService;
import gym.services.ReportService;
import gym.services.ScheduleService;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

public final class ConsoleApp {
    private final Scanner input;
    private final AuthService auth;
    private final PeopleService people;
    private final PlanService plans;
    private final MembershipService memberships;
    private final PaymentService payments;
    private final ScheduleService schedule;
    private final ReportService reports;

    public ConsoleApp(Scanner input, AuthService auth, PeopleService people, PlanService plans,
                      MembershipService memberships, PaymentService payments, ScheduleService schedule,
                      ReportService reports) {
        this.input = input;
        this.auth = auth;
        this.people = people;
        this.plans = plans;
        this.memberships = memberships;
        this.payments = payments;
        this.schedule = schedule;
        this.reports = reports;
    }

    public void run() {
        System.out.println("=== Gym Membership Management System ===");
        while (input.hasNextLine()) {
            if (auth.getCurrentUser() == null) {
                if (!login()) break;
            } else {
                route();
            }
        }
        auth.logout();
        System.out.println("Goodbye.");
    }

    private boolean login() {
        System.out.println("\nSign in (or type 'exit' as the user ID to quit)");
        String userId = prompt("User ID: ");
        if (userId.equalsIgnoreCase("exit")) return false;
        String password = prompt("Password: ");
        try {
            User user = auth.login(userId, password);
            System.out.println("Welcome, " + user.getName() + " (" + user.getRole() + ").");
        } catch (IllegalArgumentException ex) {
            System.out.println("Sign-in failed: " + ex.getMessage());
        }
        return true;
    }

    private void route() {
        User user = auth.getCurrentUser();
        System.out.println("\n--- " + user.getRole() + " MENU ---");
        if (user.getRole() == Role.ADMIN) {
            System.out.println("1) People  2) Plans  3) Memberships  4) Schedule  5) Reports  6) User accounts  7) Profile  0) Log out");
        } else if (user.getRole() == Role.STAFF) {
            System.out.println("1) People  2) Memberships  3) Schedule  4) Reports  5) Profile  0) Log out");
        } else {
            System.out.println("1) My membership  2) My training sessions  3) Profile  0) Log out");
        }
        String choice = prompt("> ");
        try {
            if (user.getRole() == Role.ADMIN) {
                switch (choice) {
                    case "1" -> peopleMenu();
                    case "2" -> planMenu();
                    case "3" -> membershipMenu();
                    case "4" -> scheduleMenu();
                    case "5" -> reportMenu();
                    case "6" -> accountMenu();
                    case "7" -> profileMenu(user);
                    case "0" -> auth.logout();
                    default -> System.out.println("Choose one of the listed options.");
                }
            } else if (user.getRole() == Role.STAFF) {
                switch (choice) {
                    case "1" -> peopleMenu();
                    case "2" -> membershipMenu();
                    case "3" -> scheduleMenu();
                    case "4" -> reportMenu();
                    case "5" -> profileMenu(user);
                    case "0" -> auth.logout();
                    default -> System.out.println("Choose one of the listed options.");
                }
            } else {
                switch (choice) {
                    case "1" -> myMembership(user);
                    case "2" -> mySessions(user);
                    case "3" -> profileMenu(user);
                    case "0" -> auth.logout();
                    default -> System.out.println("Choose one of the listed options.");
                }
            }
        } catch (IOException | IllegalArgumentException | IllegalStateException ex) {
            System.out.println("Operation failed: " + ex.getMessage());
        }
    }

    private void peopleMenu() throws IOException {
        String type = prompt("Manage (M)embers or (T)rainers? ").trim().toUpperCase();
        if (type.equals("M")) memberMenu();
        else if (type.equals("T")) trainerMenu();
        else System.out.println("Choose M or T.");
    }

    private void memberMenu() throws IOException {
        System.out.println("Member: 1) Add 2) Update 3) Delete 4) List 5) Search 0) Back");
        switch (prompt("> ")) {
            case "1" -> {
                Member member = people.addMember(required("Name: "), required("Email: "), required("Phone: "));
                System.out.println("Added " + member);
            }
            case "2" -> {
                String id = required("Member ID: ");
                people.updateMember(id, required("Name: "), required("Email: "), required("Phone: "));
                System.out.println("Member updated.");
            }
            case "3" -> {
                people.deleteMember(required("Member ID: "));
                System.out.println("Member deleted.");
            }
            case "4" -> people.listMembers().forEach(System.out::println);
            case "5" -> print(people.searchMembers(required("ID or partial name: ")));
            case "0" -> { }
            default -> System.out.println("Choose one of the listed options.");
        }
    }

    private void trainerMenu() throws IOException {
        System.out.println("Trainer: 1) Add 2) Update 3) Delete 4) List 5) Search 0) Back");
        switch (prompt("> ")) {
            case "1" -> System.out.println("Added " + people.addTrainer(required("Name: "), required("Email: "),
                    required("Phone: "), required("Specialty: ")));
            case "2" -> {
                String id = required("Trainer ID: ");
                people.updateTrainer(id, required("Name: "), required("Email: "), required("Phone: "),
                        required("Specialty: "));
                System.out.println("Trainer updated.");
            }
            case "3" -> {
                people.deleteTrainer(required("Trainer ID: "));
                System.out.println("Trainer deleted.");
            }
            case "4" -> people.listTrainers().forEach(System.out::println);
            case "5" -> print(people.searchTrainers(required("ID or partial name: ")));
            case "0" -> { }
            default -> System.out.println("Choose one of the listed options.");
        }
    }

    private void planMenu() throws IOException {
        System.out.println("Plans: 1) Add 2) Update 3) List 0) Back");
        switch (prompt("> ")) {
            case "1" -> System.out.println("Added " + plans.addPlan(required("Plan name: "), money("Price: "),
                    integer("Duration in days: ")));
            case "2" -> {
                String id = required("Plan ID: ");
                plans.updatePlan(id, required("Plan name: "), money("Price: "), integer("Duration in days: "));
                System.out.println("Plan updated.");
            }
            case "3" -> plans.listPlans().forEach(System.out::println);
            case "0" -> { }
            default -> System.out.println("Choose one of the listed options.");
        }
    }

    private void membershipMenu() throws IOException {
        System.out.println("Memberships: 1) Register 2) Renew 3) Cancel 4) List 0) Back");
        switch (prompt("> ")) {
            case "1" -> {
                showMembersAndPlans();
                System.out.println("Created " + memberships.register(required("Member ID: "), required("Plan ID: "),
                        paymentMethod()));
            }
            case "2" -> System.out.println("Renewed " + memberships.renew(required("Subscription ID: "), paymentMethod()));
            case "3" -> {
                memberships.cancel(required("Subscription ID: "));
                System.out.println("Subscription cancelled.");
            }
            case "4" -> memberships.listSubscriptions().forEach(System.out::println);
            case "0" -> { }
            default -> System.out.println("Choose one of the listed options.");
        }
    }

    private void showMembersAndPlans() {
        System.out.println("Members:");
        people.listMembers().forEach(System.out::println);
        System.out.println("Plans:");
        plans.listPlans().forEach(System.out::println);
    }

    private void scheduleMenu() throws IOException {
        System.out.println("Schedule: 1) Book 2) Reschedule 3) Cancel 4) List 0) Back");
        switch (prompt("> ")) {
            case "1" -> {
                people.listMembers().forEach(System.out::println);
                people.listTrainers().forEach(System.out::println);
                System.out.println("Booked " + schedule.book(required("Member ID: "), required("Trainer ID: "),
                        dateTime("Start (yyyy-MM-ddTHH:mm): "), dateTime("End (yyyy-MM-ddTHH:mm): ")));
            }
            case "2" -> {
                String sessionId = required("Session ID: ");
                people.listTrainers().forEach(System.out::println);
                schedule.reschedule(sessionId, required("New trainer ID: "),
                        dateTime("New start (yyyy-MM-ddTHH:mm): "), dateTime("New end (yyyy-MM-ddTHH:mm): "));
                System.out.println("Session updated.");
            }
            case "3" -> {
                schedule.cancel(required("Session ID: "));
                System.out.println("Session cancelled.");
            }
            case "4" -> schedule.listSessions().forEach(System.out::println);
            case "0" -> { }
            default -> System.out.println("Choose one of the listed options.");
        }
    }

    private void reportMenu() throws IOException {
        System.out.println("Reports: 1) Memberships 2) Payments by date 3) Sessions per trainer 0) Back");
        switch (prompt("> ")) {
            case "1" -> System.out.print(reports.membershipReport());
            case "2" -> System.out.print(reports.paymentReport(date("From (yyyy-MM-dd): "),
                    date("To (yyyy-MM-dd): ")));
            case "3" -> System.out.print(reports.sessionsByTrainerReport());
            case "0" -> { }
            default -> System.out.println("Choose one of the listed options.");
        }
    }

    private void accountMenu() throws IOException {
        System.out.println("Existing users:");
        auth.listUsers().forEach(user -> System.out.println(user.getUserId() + " | " + user.getRole()
                + " | " + user.getName()));
        System.out.println("Create a new account:");
        String userId = required("User ID: ");
        Role role = enumValue(Role.class, "Role (ADMIN, STAFF, MEMBER): ");
        String memberId = null;
        if (role == Role.MEMBER) {
            people.listMembers().forEach(System.out::println);
            memberId = required("Linked member ID: ");
            people.requireMember(memberId);
        }
        User created = auth.createUser(userId, role, memberId, required("Name: "), required("Email: "),
                required("Phone: "), required("Password (8+ characters): "));
        System.out.println("Created account " + created.getUserId() + ".");
    }

    private void profileMenu(User user) throws IOException {
        System.out.println("Profile: " + user.getUserId() + " | " + user.getRole() + " | " + user.getName()
                + " | " + user.getEmail() + " | " + user.getPhone());
        System.out.println("1) Edit profile 2) Change password 0) Back");
        switch (prompt("> ")) {
            case "1" -> {
                auth.updateProfile(user, required("Name: "), required("Email: "), required("Phone: "));
                System.out.println("Profile updated.");
            }
            case "2" -> {
                auth.changePassword(user, required("Current password: "), required("New password (8+ characters): "));
                System.out.println("Password changed.");
            }
            case "0" -> { }
            default -> System.out.println("Choose one of the listed options.");
        }
    }

    private void myMembership(User user) throws IOException {
        if (user.getMemberId() == null) {
            System.out.println("This account is not linked to a member record.");
            return;
        }
        memberships.subscriptionsForMember(user.getMemberId()).forEach(System.out::println);
    }

    private void mySessions(User user) throws IOException {
        if (user.getMemberId() == null) {
            System.out.println("This account is not linked to a member record.");
            return;
        }
        List<TrainingSession> mySessions = schedule.sessionsForMember(user.getMemberId());
        mySessions.forEach(System.out::println);
        System.out.println("1) Book a session 2) Cancel one of my sessions 0) Back");
        switch (prompt("> ")) {
            case "1" -> {
                people.listTrainers().forEach(System.out::println);
                System.out.println("Booked " + schedule.book(user.getMemberId(), required("Trainer ID: "),
                        dateTime("Start (yyyy-MM-ddTHH:mm): "), dateTime("End (yyyy-MM-ddTHH:mm): ")));
            }
            case "2" -> {
                String id = required("Session ID: ");
                if (mySessions.stream().noneMatch(session -> session.getSessionId().equalsIgnoreCase(id))) {
                    throw new IllegalArgumentException("That session does not belong to your account.");
                }
                schedule.cancel(id);
                System.out.println("Session cancelled.");
            }
            case "0" -> { }
            default -> System.out.println("Choose one of the listed options.");
        }
    }

    private PaymentMethod paymentMethod() {
        return enumValue(PaymentMethod.class, "Payment method (CASH, CARD, BANK_TRANSFER): ");
    }

    private <T extends Enum<T>> T enumValue(Class<T> type, String label) {
        while (input.hasNextLine()) {
            try {
                return Enum.valueOf(type, required(label).trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                System.out.println("Invalid choice. Expected: " + String.join(", ",
                        java.util.Arrays.stream(type.getEnumConstants()).map(Enum::name).toList()));
            }
        }
        throw new IllegalStateException("Input ended.");
    }

    private BigDecimal money(String label) {
        try {
            return new BigDecimal(required(label));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Enter a valid monetary amount.");
        }
    }

    private int integer(String label) {
        try {
            return Integer.parseInt(required(label));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Enter a whole number.");
        }
    }

    private LocalDate date(String label) {
        try {
            return LocalDate.parse(required(label));
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Enter a date in yyyy-MM-dd format.");
        }
    }

    private LocalDateTime dateTime(String label) {
        try {
            return LocalDateTime.parse(required(label));
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Enter a date and time in yyyy-MM-ddTHH:mm format.");
        }
    }

    private String required(String label) {
        String value = prompt(label).trim();
        if (value.isEmpty()) throw new IllegalArgumentException("A value is required.");
        return value;
    }

    private String prompt(String label) {
        System.out.print(label);
        return input.hasNextLine() ? input.nextLine() : "";
    }

    private static void print(List<?> values) {
        if (values.isEmpty()) System.out.println("No matching records.");
        else values.forEach(System.out::println);
    }
}
