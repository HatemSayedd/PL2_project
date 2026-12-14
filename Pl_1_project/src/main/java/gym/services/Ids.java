package gym.services;

import java.util.UUID;

final class Ids {
    private Ids() { }

    static String create(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
