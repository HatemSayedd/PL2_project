package gym.models;

import java.io.Serializable;
import java.util.Objects;

public final class User implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String userId;
    private final Role role;
    private final String memberId;
    private String name;
    private String email;
    private String phone;
    private String passwordHash;

    public User(String userId, Role role, String memberId, String name, String email,
                String phone, String passwordHash) {
        this.userId = requireText(userId, "User ID");
        this.role = Objects.requireNonNull(role, "Role is required");
        this.memberId = memberId == null || memberId.isBlank() ? null : memberId.trim();
        this.name = requireText(name, "Name");
        this.email = requireText(email, "Email");
        this.phone = requireText(phone, "Phone");
        this.passwordHash = requireText(passwordHash, "Password hash");
    }

    private static String requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value.trim();
    }

    public String getUserId() { return userId; }
    public Role getRole() { return role; }
    public String getMemberId() { return memberId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getPasswordHash() { return passwordHash; }

    public void updateProfile(String name, String email, String phone) {
        this.name = requireText(name, "Name");
        this.email = requireText(email, "Email");
        this.phone = requireText(phone, "Phone");
    }

    public void changePasswordHash(String passwordHash) {
        this.passwordHash = requireText(passwordHash, "Password hash");
    }
}
