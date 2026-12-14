package gym.models;

import java.io.Serializable;

public final class Member implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String memberId;
    private String name;
    private String email;
    private String phone;

    public Member(String memberId, String name, String email, String phone) {
        this.memberId = requireText(memberId, "Member ID");
        update(name, email, phone);
    }

    private static String requireText(String value, String label) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(label + " is required.");
        return value.trim();
    }

    public String getMemberId() { return memberId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }

    public void update(String name, String email, String phone) {
        this.name = requireText(name, "Name");
        this.email = requireText(email, "Email");
        this.phone = requireText(phone, "Phone");
    }

    @Override
    public String toString() {
        return memberId + " | " + name + " | " + email + " | " + phone;
    }
}
