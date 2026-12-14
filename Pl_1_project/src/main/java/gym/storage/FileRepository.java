package gym.storage;

import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public final class FileRepository<T extends Serializable> {
    private final Path file;
    private final Class<T> itemType;

    public FileRepository(Path file, Class<T> itemType) {
        this.file = file;
        this.itemType = itemType;
    }

    public List<T> load() throws IOException {
        if (!Files.exists(file)) return new ArrayList<>();
        try (ObjectInputStream input = new ObjectInputStream(Files.newInputStream(file))) {
            input.setObjectInputFilter(info -> {
                if (info.depth() > 20 || info.references() > 100_000 || info.arrayLength() > 100_000) {
                    return ObjectInputFilter.Status.REJECTED;
                }
                Class<?> type = info.serialClass();
                if (type == null) return ObjectInputFilter.Status.UNDECIDED;
                while (type.isArray()) type = type.getComponentType();
                if (type.isPrimitive()) return ObjectInputFilter.Status.ALLOWED;
                String name = type.getName();
                return name.startsWith("java.lang.") || name.startsWith("java.util.")
                        || name.startsWith("java.math.")
                        || name.startsWith("java.time.") || name.startsWith("gym.models.")
                        ? ObjectInputFilter.Status.ALLOWED : ObjectInputFilter.Status.REJECTED;
            });
            Object value = input.readObject();
            if (!(value instanceof List<?> values)) {
                throw new IOException("Invalid data format in " + file + ".");
            }
            List<T> result = new ArrayList<>(values.size());
            for (Object item : values) {
                if (!itemType.isInstance(item)) {
                    throw new IOException("Unexpected record type in " + file + ".");
                }
                result.add(itemType.cast(item));
            }
            return result;
        } catch (ClassNotFoundException ex) {
            throw new IOException("Could not read stored records from " + file + ".", ex);
        }
    }

    public void save(List<T> values) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        Path temporary = Files.createTempFile(parent, file.getFileName().toString(), ".tmp");
        try {
            try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(temporary))) {
                output.writeObject(new ArrayList<>(values));
            }
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
