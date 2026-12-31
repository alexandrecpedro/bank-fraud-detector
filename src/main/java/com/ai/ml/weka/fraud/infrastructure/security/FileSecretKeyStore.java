package com.ai.ml.weka.fraud.infrastructure.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.EnumMap;
import java.util.Map;

/** Keeps each key in its own file, readable only by the owner. An existing key is never overwritten. */
@Component
public class FileSecretKeyStore implements ISecretKeyStore {

    private static final String ALGORITHM = "HmacSHA256";
    private static final int KEY_BYTES = 32;

    private final Path directory;
    private final SecureRandom random = new SecureRandom();
    private final Map<ESecretKey, SecretKey> loaded = new EnumMap<>(ESecretKey.class);

    public FileSecretKeyStore(@Value("${fraud.security.secrets-directory:secrets}") String directory) {
        this.directory = Path.of(directory);
    }

    @Override
    public synchronized SecretKey key(ESecretKey secretKey) {
        return loaded.computeIfAbsent(secretKey, this::load);
    }

    private SecretKey load(ESecretKey secretKey) {
        Path file = directory.resolve(secretKey.fileName());
        try {
            if (Files.notExists(file)) {
                create(file);
            }
            return toKey(Files.readAllBytes(file), file);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not load the secret key " + file, exception);
        }
    }

    /** Writes a complete temporary file and then links it, so no one ever reads half a key. */
    private void create(Path file) throws IOException {
        Files.createDirectories(directory);
        Path temporary = Files.createTempFile(directory, "key", ".tmp");
        try {
            byte[] bytes = new byte[KEY_BYTES];
            random.nextBytes(bytes);
            Files.write(temporary, bytes);
            Files.createLink(file, temporary);
        } catch (FileAlreadyExistsException alreadyCreated) {
            // Another instance created the key first: that one is used.
        } finally {
            Files.delete(temporary);
        }
    }

    private static SecretKey toKey(byte[] bytes, Path file) {
        if (bytes.length != KEY_BYTES) {
            throw new IllegalStateException("The secret key " + file + " is corrupted");
        }
        return new SecretKeySpec(bytes, ALGORITHM);
    }
}
