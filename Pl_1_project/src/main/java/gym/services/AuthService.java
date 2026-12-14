package gym.services;

import gym.models.Role;
import gym.models.User;
import gym.storage.FileRepository;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

public final class AuthService {
    private static final int ITERATIONS = 120_000;
    private static final int KEY_BITS = 256;
    private final FileRepository<User> repository;
    private final List<User> users;
    private User currentUser;

    public AuthService(FileRepository<User> repository) throws IOException {
        this.repository = repository;
        this.users = repository.load();
    }

    public User login(String userId, String password) {
        Optional<User> match = users.stream().filter(user -> user.getUserId().equalsIgnoreCase(userId.trim()))
                .findFirst();
        if (match.isPresent() && verify(password, match.get().getPasswordHash())) {
            currentUser = match.get();
            return currentUser;
        }
        throw new IllegalArgumentException("Invalid user ID or password.");
    }

    public void logout() { currentUser = null; }
    public User getCurrentUser() { return currentUser; }
    public List<User> listUsers() { return List.copyOf(users); }

    public User createUser(String userId, Role role, String memberId, String name, String email,
                           String phone, String password) throws IOException {
        if (findById(userId).isPresent()) throw new IllegalArgumentException("That user ID already exists.");
        User user = new User(userId, role, memberId, name, email, phone, hash(password));
        users.add(user);
        repository.save(users);
        return user;
    }

    public void ensureDefaultAdmin() throws IOException {
        if (users.isEmpty()) {
            createUser("admin", Role.ADMIN, null, "Gym Administrator", "admin@gym.local",
                    "000-000-0000", "admin123");
        } else if (users.stream().noneMatch(user -> user.getRole() == Role.ADMIN)) {
            throw new IllegalStateException("No ADMIN account exists. Add one before continuing.");
        }
    }

    public void updateProfile(User user, String name, String email, String phone) throws IOException {
        user.updateProfile(name, email, phone);
        repository.save(users);
    }

    public void changePassword(User user, String currentPassword, String newPassword) throws IOException {
        if (!verify(currentPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }
        user.changePasswordHash(hash(newPassword));
        repository.save(users);
    }

    private Optional<User> findById(String userId) {
        return users.stream().filter(user -> user.getUserId().equalsIgnoreCase(userId)).findFirst();
    }

    private static String hash(String password) {
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Password must contain at least 8 characters.");
        }
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        byte[] derived = derive(password.toCharArray(), salt);
        return Base64.getEncoder().encodeToString(salt) + "$" + Base64.getEncoder().encodeToString(derived);
    }

    private static boolean verify(String password, String stored) {
        if (password == null || stored == null) return false;
        String[] parts = stored.split("\\$", -1);
        if (parts.length != 2) return false;
        try {
            byte[] salt = Base64.getDecoder().decode(parts[0]);
            byte[] expected = Base64.getDecoder().decode(parts[1]);
            return java.security.MessageDigest.isEqual(expected, derive(password.toCharArray(), salt));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static byte[] derive(char[] password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Password hashing is unavailable.", ex);
        } finally {
            spec.clearPassword();
            java.util.Arrays.fill(password, '\0');
        }
    }
}
