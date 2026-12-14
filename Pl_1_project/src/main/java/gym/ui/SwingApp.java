package gym.ui;

import gym.models.Member;
import gym.models.MembershipPlan;
import gym.models.Payment;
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

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;

public final class SwingApp {
    private static final Color NAVY = new Color(20, 32, 55);
    private static final Color BLUE = new Color(28, 132, 190);

    private final AuthService auth;
    private final PeopleService people;
    private final PlanService plans;
    private final MembershipService memberships;
    private final PaymentService payments;
    private final ScheduleService schedule;
    private final ReportService reports;
    private JFrame frame;
    private JTabbedPane tabs;

    public SwingApp(AuthService auth, PeopleService people, PlanService plans, MembershipService memberships,
                    PaymentService payments, ScheduleService schedule, ReportService reports) {
        this.auth = auth;
        this.people = people;
        this.plans = plans;
        this.memberships = memberships;
        this.payments = payments;
        this.schedule = schedule;
        this.reports = reports;
    }

    public void show() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException
                 | javax.swing.UnsupportedLookAndFeelException ex) {
            throw new IllegalStateException("Could not initialize the desktop interface.", ex);
        }
        showLogin();
    }

    private void showLogin() {
        frame = new JFrame("Gym Membership Management System");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(420, 310));
        frame.setResizable(false);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));
        root.add(title("Welcome to the Gym", "Sign in to manage memberships and training"), BorderLayout.NORTH);

        JTextField userId = new JTextField();
        JPasswordField password = new JPasswordField();
        JPanel fields = new JPanel(new GridLayout(0, 1, 6, 6));
        fields.add(new JLabel("User ID"));
        fields.add(userId);
        fields.add(new JLabel("Password"));
        fields.add(password);
        root.add(fields, BorderLayout.CENTER);

        JLabel status = new JLabel(" ");
        JButton login = button("Sign in");
        login.addActionListener(event -> {
            try {
                auth.login(userId.getText(), new String(password.getPassword()));
                showDashboard();
            } catch (IllegalArgumentException ex) {
                status.setForeground(new Color(175, 45, 45));
                status.setText(ex.getMessage());
                password.setText("");
            }
        });
        password.addActionListener(event -> login.doClick());
        JPanel bottom = new JPanel(new BorderLayout(8, 8));
        bottom.add(status, BorderLayout.CENTER);
        bottom.add(login, BorderLayout.EAST);
        root.add(bottom, BorderLayout.SOUTH);

        frame.setContentPane(root);
        frame.getRootPane().setDefaultButton(login);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        userId.requestFocusInWindow();
    }

    private void showDashboard() {
        User user = auth.getCurrentUser();
        JFrame previousFrame = frame;
        JFrame dashboard = new JFrame("Gym Management - " + user.getRole());
        dashboard.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        dashboard.setMinimumSize(new Dimension(900, 600));
        dashboard.setSize(1120, 720);

        JPanel root = new JPanel(new BorderLayout());
        JPanel header = new JPanel(new BorderLayout(12, 4));
        header.setBackground(NAVY);
        header.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 18));
        JLabel brand = new JLabel("GYM  /  " + user.getRole() + "  /  " + user.getName());
        brand.setForeground(Color.WHITE);
        brand.setFont(brand.getFont().deriveFont(Font.BOLD, 16f));
        JButton logout = button("Log out");
        logout.addActionListener(event -> {
            auth.logout();
            frame.dispose();
            showLogin();
        });
        header.add(brand, BorderLayout.CENTER);
        header.add(logout, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        tabs = new JTabbedPane();
        if (user.getRole() == Role.ADMIN || user.getRole() == Role.STAFF) {
            tabs.addTab("People", peoplePanel());
            if (user.getRole() == Role.ADMIN) tabs.addTab("Plans", plansPanel());
            tabs.addTab("Memberships", membershipsPanel(false));
            tabs.addTab("Schedule", schedulePanel(false));
            tabs.addTab("Reports", reportsPanel());
            if (user.getRole() == Role.ADMIN) tabs.addTab("Accounts", accountsPanel());
        } else {
            tabs.addTab("My Membership", membershipsPanel(true));
            tabs.addTab("My Training", schedulePanel(true));
        }
        tabs.addTab("My Profile", profilePanel());
        root.add(tabs, BorderLayout.CENTER);

        dashboard.setContentPane(root);
        dashboard.setLocationRelativeTo(null);
        dashboard.setVisible(true);
        frame = dashboard;
        previousFrame.dispose();
    }

    private JTabbedPane peoplePanel() {
        JTabbedPane peopleTabs = new JTabbedPane();
        peopleTabs.addTab("Members", memberPanel());
        peopleTabs.addTab("Trainers", trainerPanel());
        return peopleTabs;
    }

    private JPanel memberPanel() {
        JTable table = table("Member ID", "Name", "Email", "Phone");
        Runnable refresh = () -> fill(table, people.listMembers().stream()
                .map(member -> new Object[]{member.getMemberId(), member.getName(), member.getEmail(), member.getPhone()})
                .toList());
        JPanel panel = searchableTable(table, refresh);
        addToolbar(panel, button("Add"), button("Edit selected"), button("Delete selected"));
        JButton[] buttons = toolbarButtons(panel);
        buttons[0].addActionListener(event -> act(() -> {
            String[] values = form("New member", new String[]{"Name", "Email", "Phone"}, new String[]{"", "", ""});
            if (values != null) people.addMember(values[0], values[1], values[2]);
            refresh.run();
        }));
        buttons[1].addActionListener(event -> act(() -> {
            Member member = people.requireMember(selectedId(table));
            String[] values = form("Edit member", new String[]{"Name", "Email", "Phone"},
                    new String[]{member.getName(), member.getEmail(), member.getPhone()});
            if (values != null) people.updateMember(member.getMemberId(), values[0], values[1], values[2]);
            refresh.run();
        }));
        buttons[2].addActionListener(event -> act(() -> {
            String id = selectedId(table);
            if (confirm("Delete member " + id + "?")) people.deleteMember(id);
            refresh.run();
        }));
        refresh.run();
        return panel;
    }

    private JPanel trainerPanel() {
        JTable table = table("Trainer ID", "Name", "Email", "Phone", "Specialty");
        Runnable refresh = () -> fill(table, people.listTrainers().stream()
                .map(trainer -> new Object[]{trainer.getTrainerId(), trainer.getName(), trainer.getEmail(),
                        trainer.getPhone(), trainer.getSpecialty()}).toList());
        JPanel panel = searchableTable(table, refresh);
        addToolbar(panel, button("Add"), button("Edit selected"), button("Delete selected"));
        JButton[] buttons = toolbarButtons(panel);
        buttons[0].addActionListener(event -> act(() -> {
            String[] values = form("New trainer", new String[]{"Name", "Email", "Phone", "Specialty"},
                    new String[]{"", "", "", ""});
            if (values != null) people.addTrainer(values[0], values[1], values[2], values[3]);
            refresh.run();
        }));
        buttons[1].addActionListener(event -> act(() -> {
            Trainer trainer = people.requireTrainer(selectedId(table));
            String[] values = form("Edit trainer", new String[]{"Name", "Email", "Phone", "Specialty"},
                    new String[]{trainer.getName(), trainer.getEmail(), trainer.getPhone(), trainer.getSpecialty()});
            if (values != null) people.updateTrainer(trainer.getTrainerId(), values[0], values[1], values[2], values[3]);
            refresh.run();
        }));
        buttons[2].addActionListener(event -> act(() -> {
            String id = selectedId(table);
            if (confirm("Delete trainer " + id + "?")) people.deleteTrainer(id);
            refresh.run();
        }));
        refresh.run();
        return panel;
    }

    private JPanel plansPanel() {
        JTable table = table("Plan ID", "Name", "Price", "Duration (days)");
        Runnable refresh = () -> fill(table, plans.listPlans().stream()
                .map(plan -> new Object[]{plan.getPlanId(), plan.getName(), plan.getPrice(), plan.getDurationInDays()})
                .toList());
        JPanel panel = tablePanel(table);
        addToolbar(panel, button("Add plan"), button("Edit selected"));
        JButton[] buttons = toolbarButtons(panel);
        buttons[0].addActionListener(event -> act(() -> {
            String[] values = form("New membership plan", new String[]{"Plan name", "Price", "Duration in days"},
                    new String[]{"", "", ""});
            if (values != null) plans.addPlan(values[0], new java.math.BigDecimal(values[1]),
                    Integer.parseInt(values[2]));
            refresh.run();
        }));
        buttons[1].addActionListener(event -> act(() -> {
            MembershipPlan plan = plans.requirePlan(selectedId(table));
            String[] values = form("Edit plan", new String[]{"Plan name", "Price", "Duration in days"},
                    new String[]{plan.getName(), plan.getPrice().toPlainString(),
                            Integer.toString(plan.getDurationInDays())});
            if (values != null) plans.updatePlan(plan.getPlanId(), values[0], new java.math.BigDecimal(values[1]),
                    Integer.parseInt(values[2]));
            refresh.run();
        }));
        refresh.run();
        return panel;
    }

    private JPanel membershipsPanel(boolean ownOnly) {
        JTable table = table("Subscription ID", "Member ID", "Plan ID", "Start", "End", "Status");
        Runnable refresh = () -> act(() -> {
            List<Subscription> values = memberships.listSubscriptions();
            if (ownOnly) {
                String memberId = auth.getCurrentUser().getMemberId();
                values = memberId == null ? List.of() : values.stream()
                        .filter(item -> item.getMemberId().equalsIgnoreCase(memberId)).toList();
            }
            fill(table, values.stream().map(item -> new Object[]{item.getSubscriptionId(), item.getMemberId(),
                    item.getPlanId(), item.getStartDate(), item.getEndDate(), item.getStatus()}).toList());
        });
        JPanel panel = tablePanel(table);
        if (!ownOnly) {
            addToolbar(panel, button("Register member"), button("Renew selected"), button("Cancel selected"));
            JButton[] buttons = toolbarButtons(panel);
            buttons[0].addActionListener(event -> act(() -> {
                Member member = choose("Select member", people.listMembers().toArray(Member[]::new));
                if (member == null) return;
                MembershipPlan plan = choose("Select plan", plans.listPlans().toArray(MembershipPlan[]::new));
                if (plan == null) return;
                PaymentMethod method = choose("Payment method", PaymentMethod.values());
                if (method != null) memberships.register(member.getMemberId(), plan.getPlanId(), method);
                refresh.run();
            }));
            buttons[1].addActionListener(event -> act(() -> {
                String id = selectedId(table);
                PaymentMethod method = choose("Payment method", PaymentMethod.values());
                if (method != null) memberships.renew(id, method);
                refresh.run();
            }));
            buttons[2].addActionListener(event -> act(() -> {
                String id = selectedId(table);
                if (confirm("Cancel subscription " + id + "?")) memberships.cancel(id);
                refresh.run();
            }));
        }
        refresh.run();
        return panel;
    }

    private JPanel schedulePanel(boolean ownOnly) {
        JTable table = table("Session ID", "Member ID", "Trainer ID", "Start", "End", "Status");
        Runnable refresh = () -> {
            List<TrainingSession> values = schedule.listSessions();
            if (ownOnly) {
                String memberId = auth.getCurrentUser().getMemberId();
                values = memberId == null ? List.of() : values.stream()
                        .filter(item -> item.getMemberId().equalsIgnoreCase(memberId)).toList();
            }
            fill(table, values.stream().map(item -> new Object[]{item.getSessionId(), item.getMemberId(),
                    item.getTrainerId(), item.getStartTime(), item.getEndTime(), item.getStatus()}).toList());
        };
        JPanel panel = tablePanel(table);
        if (ownOnly) {
            addToolbar(panel, button("Book session"), button("Cancel selected"));
            JButton[] buttons = toolbarButtons(panel);
            buttons[0].addActionListener(event -> act(() -> {
                User user = auth.getCurrentUser();
                Trainer trainer = choose("Select trainer", people.listTrainers().toArray(Trainer[]::new));
                if (trainer == null) return;
                String[] times = form("Book training", new String[]{"Start (yyyy-MM-ddTHH:mm)",
                        "End (yyyy-MM-ddTHH:mm)"}, new String[]{"", ""});
                if (times != null) schedule.book(user.getMemberId(), trainer.getTrainerId(),
                        LocalDateTime.parse(times[0]), LocalDateTime.parse(times[1]));
                refresh.run();
            }));
            buttons[1].addActionListener(event -> act(() -> {
                String id = selectedId(table);
                if (confirm("Cancel session " + id + "?")) schedule.cancel(id);
                refresh.run();
            }));
        } else {
            addToolbar(panel, button("Book session"), button("Reschedule selected"), button("Cancel selected"));
            JButton[] buttons = toolbarButtons(panel);
            buttons[0].addActionListener(event -> act(() -> {
                Member member = choose("Select member", people.listMembers().toArray(Member[]::new));
                if (member == null) return;
                Trainer trainer = choose("Select trainer", people.listTrainers().toArray(Trainer[]::new));
                if (trainer == null) return;
                String[] times = form("Book training", new String[]{"Start (yyyy-MM-ddTHH:mm)",
                        "End (yyyy-MM-ddTHH:mm)"}, new String[]{"", ""});
                if (times != null) schedule.book(member.getMemberId(), trainer.getTrainerId(),
                        LocalDateTime.parse(times[0]), LocalDateTime.parse(times[1]));
                refresh.run();
            }));
            buttons[1].addActionListener(event -> act(() -> {
                String id = selectedId(table);
                Trainer trainer = choose("Select trainer", people.listTrainers().toArray(Trainer[]::new));
                if (trainer == null) return;
                String[] times = form("Reschedule training", new String[]{"Start (yyyy-MM-ddTHH:mm)",
                        "End (yyyy-MM-ddTHH:mm)"}, new String[]{"", ""});
                if (times != null) schedule.reschedule(id, trainer.getTrainerId(),
                        LocalDateTime.parse(times[0]), LocalDateTime.parse(times[1]));
                refresh.run();
            }));
            buttons[2].addActionListener(event -> act(() -> {
                String id = selectedId(table);
                if (confirm("Cancel session " + id + "?")) schedule.cancel(id);
                refresh.run();
            }));
        }
        refresh.run();
        return panel;
    }

    private JPanel reportsPanel() {
        JTextArea output = new JTextArea();
        output.setEditable(false);
        output.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JPanel toolbar = new JPanel();
        JButton membershipsButton = button("Membership report");
        JButton paymentsButton = button("Payments by date");
        JButton sessionsButton = button("Sessions per trainer");
        toolbar.add(membershipsButton);
        toolbar.add(paymentsButton);
        toolbar.add(sessionsButton);
        panel.add(toolbar, BorderLayout.NORTH);
        panel.add(new JScrollPane(output), BorderLayout.CENTER);
        membershipsButton.addActionListener(event -> act(() -> output.setText(reports.membershipReport())));
        paymentsButton.addActionListener(event -> act(() -> {
            String[] dates = form("Payment date range", new String[]{"From (yyyy-MM-dd)", "To (yyyy-MM-dd)"},
                    new String[]{LocalDate.now().withDayOfMonth(1).toString(), LocalDate.now().toString()});
            if (dates != null) output.setText(reports.paymentReport(LocalDate.parse(dates[0]), LocalDate.parse(dates[1])));
        }));
        sessionsButton.addActionListener(event -> output.setText(reports.sessionsByTrainerReport()));
        return panel;
    }

    private JPanel accountsPanel() {
        JTable table = table("User ID", "Name", "Role", "Member ID", "Email", "Phone");
        Runnable refresh = () -> fill(table, auth.listUsers().stream()
                .map(user -> new Object[]{user.getUserId(), user.getName(), user.getRole(),
                        user.getMemberId() == null ? "" : user.getMemberId(), user.getEmail(), user.getPhone()})
                .toList());
        JPanel panel = tablePanel(table);
        addToolbar(panel, button("Create account"));
        toolbarButtons(panel)[0].addActionListener(event -> act(() -> {
            String[] values = form("New account", new String[]{"User ID", "Name", "Email", "Phone", "Password (8+ characters)"},
                    new String[]{"", "", "", "", ""});
            if (values == null) return;
            Role role = choose("Select account role", Role.values());
            if (role == null) return;
            String memberId = null;
            if (role == Role.MEMBER) {
                Member member = choose("Link member record", people.listMembers().toArray(Member[]::new));
                if (member == null) return;
                memberId = member.getMemberId();
            }
            auth.createUser(values[0], role, memberId, values[1], values[2], values[3], values[4]);
            refresh.run();
        }));
        refresh.run();
        return panel;
    }

    private JPanel profilePanel() {
        User user = auth.getCurrentUser();
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(BorderFactory.createEmptyBorder(24, 30, 24, 30));
        JPanel details = new JPanel(new GridLayout(0, 1, 8, 8));
        details.add(new JLabel("User ID: " + user.getUserId()));
        details.add(new JLabel("Role: " + user.getRole()));
        details.add(new JLabel("Linked member: " + (user.getMemberId() == null ? "None" : user.getMemberId())));
        panel.add(details, BorderLayout.NORTH);
        JPanel actions = new JPanel();
        JButton edit = button("Edit profile");
        JButton changePassword = button("Change password");
        actions.add(edit);
        actions.add(changePassword);
        panel.add(actions, BorderLayout.CENTER);
        edit.addActionListener(event -> act(() -> {
            String[] values = form("Edit profile", new String[]{"Name", "Email", "Phone"},
                    new String[]{user.getName(), user.getEmail(), user.getPhone()});
            if (values != null) {
                auth.updateProfile(user, values[0], values[1], values[2]);
                showDashboard();
            }
        }));
        changePassword.addActionListener(event -> act(() -> {
            String[] values = form("Change password", new String[]{"Current password", "New password (8+ characters)"},
                    new String[]{"", ""});
            if (values != null) auth.changePassword(user, values[0], values[1]);
            if (values != null) info("Password changed successfully.");
        }));
        return panel;
    }

    private JPanel searchableTable(JTable table, Runnable refresh) {
        JPanel panel = tablePanel(table);
        JTextField search = new JTextField(22);
        JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        toolbar.add(new JLabel("Search by ID or name"), BorderLayout.WEST);
        toolbar.add(search, BorderLayout.CENTER);
        panel.add(toolbar, BorderLayout.NORTH);
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>((DefaultTableModel) table.getModel());
        table.setRowSorter(sorter);
        search.getDocument().addDocumentListener(new DocumentListener() {
            private void update() {
                String value = search.getText().trim();
                sorter.setRowFilter(value.isEmpty() ? null : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(value), 0, 1));
            }
            public void insertUpdate(DocumentEvent event) { update(); }
            public void removeUpdate(DocumentEvent event) { update(); }
            public void changedUpdate(DocumentEvent event) { update(); }
        });
        refresh.run();
        return panel;
    }

    private JPanel tablePanel(JTable table) {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private void addToolbar(JPanel panel, JButton... buttons) {
        JPanel toolbar = new JPanel();
        toolbar.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        toolbar.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        for (JButton button : buttons) toolbar.add(button);
        Component existingHeader = ((BorderLayout) panel.getLayout()).getLayoutComponent(BorderLayout.NORTH);
        if (existingHeader != null) {
            JPanel combined = new JPanel();
            combined.setLayout(new javax.swing.BoxLayout(combined, javax.swing.BoxLayout.Y_AXIS));
            combined.add(existingHeader);
            combined.add(toolbar);
            panel.remove(existingHeader);
            panel.add(combined, BorderLayout.NORTH);
            return;
        }
        panel.add(toolbar, BorderLayout.NORTH);
    }

    private static JButton[] toolbarButtons(JPanel panel) {
        Component header = ((BorderLayout) panel.getLayout()).getLayoutComponent(BorderLayout.NORTH);
        java.util.List<JButton> buttons = new java.util.ArrayList<>();
        collectButtons(header, buttons);
        return buttons.toArray(new JButton[0]);
    }

    private static void collectButtons(Component component, java.util.List<JButton> buttons) {
        if (component instanceof JButton button) {
            buttons.add(button);
        } else if (component instanceof Container container) {
            for (Component child : container.getComponents()) collectButtons(child, buttons);
        }
    }

    private static JTable table(String... columns) {
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable table = new JTable(model);
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.setFillsViewportHeight(true);
        table.setRowHeight(25);
        return table;
    }

    private static void fill(JTable table, List<Object[]> rows) {
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        model.setRowCount(0);
        rows.forEach(model::addRow);
    }

    private static String selectedId(JTable table) {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) throw new IllegalArgumentException("Select a record first.");
        return table.getValueAt(viewRow, 0).toString();
    }

    private String[] form(String title, String[] labels, String[] defaults) {
        JPanel panel = new JPanel(new GridLayout(labels.length, 2, 8, 8));
        JTextField[] fields = new JTextField[labels.length];
        for (int i = 0; i < labels.length; i++) {
            panel.add(new JLabel(labels[i]));
            fields[i] = labels[i].toLowerCase().contains("password")
                    ? new JPasswordField(defaults[i]) : new JTextField(defaults[i]);
            panel.add(fields[i]);
        }
        int result = JOptionPane.showConfirmDialog(frame, panel, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return null;
        String[] values = new String[fields.length];
        for (int i = 0; i < fields.length; i++) {
            values[i] = fields[i] instanceof JPasswordField password
                    ? new String(password.getPassword()) : fields[i].getText().trim();
            if (values[i].isBlank()) throw new IllegalArgumentException(labels[i] + " is required.");
        }
        return values;
    }

    private <T> T choose(String title, T[] values) {
        if (values.length == 0) {
            info("No records are available. Add one before continuing.");
            return null;
        }
        JComboBox<T> combo = new JComboBox<>(values);
        int result = JOptionPane.showConfirmDialog(frame, combo, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        return result == JOptionPane.OK_OPTION ? values[combo.getSelectedIndex()] : null;
    }

    private static JPanel title(String headline, String subtitle) {
        JPanel panel = new JPanel(new GridLayout(0, 1, 3, 3));
        JLabel title = new JLabel(headline);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 23f));
        title.setForeground(NAVY);
        JLabel detail = new JLabel(subtitle);
        detail.setForeground(new Color(90, 100, 115));
        panel.add(title);
        panel.add(detail);
        return panel;
    }

    private static JButton button(String label) {
        JButton button = new JButton(label);
        button.setFocusPainted(false);
        button.setBackground(BLUE);
        button.setForeground(Color.BLACK);
        return button;
    }

    private boolean confirm(String message) {
        return JOptionPane.showConfirmDialog(frame, message, "Confirm action",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    private void info(String message) {
        JOptionPane.showMessageDialog(frame, message, "Gym Management", JOptionPane.INFORMATION_MESSAGE);
    }

    private void act(UiAction action) {
        try {
            action.run();
        } catch (IOException | IllegalArgumentException | IllegalStateException | DateTimeParseException ex) {
            JOptionPane.showMessageDialog(frame, ex.getMessage(), "Could not complete action",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    @FunctionalInterface
    private interface UiAction {
        void run() throws IOException;
    }
}
