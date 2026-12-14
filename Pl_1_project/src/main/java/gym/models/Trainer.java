package gym.models;

import java.io.Serializable;

public final class Trainer implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String trainerId;
    private String name;
    private String email;
    private String phone;
    private String specialty;

    public Trainer(String trainerId, String name, String email, String phone, String specialty) {
        if (trainerId == null || trainerId.isBlank()) throw new IllegalArgumentException("Trainer ID is required.");
        this.trainerId = trainerId.trim();
        update(name, email, phone, specialty);
    }

    public String getTrainerId() { return trainerId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getSpecialty() { return specialty; }

    public void update(String name, String email, String phone, String specialty) {
        this.name = requireText(name, "Name");
        this.email = requireText(email, "Email");
        this.phone = requireText(phone, "Phone");
        this.specialty = requireText(specialty, "Specialty");
    }

    private static String requireText(String value, String label) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(label + " is required.");
        return value.trim();
    }

    @Override
    public String toString() {
        return trainerId + " | " + name + " | " + specialty + " | " + email + " | " + phone;
    }
}
