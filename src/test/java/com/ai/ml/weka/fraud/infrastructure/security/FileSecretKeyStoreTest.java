package com.ai.ml.weka.fraud.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

public class FileSecretKeyStoreTest {
    @TempDir
    Path temporaryDirectory;

    private Path directory() {
        return temporaryDirectory.resolve("secrets");
    }

    private FileSecretKeyStore newStore() {
        return new FileSecretKeyStore(directory().toString());
    }

    @Test
    void createsA256BitKeyOnFirstUse() {
        byte[] key = newStore().key(ESecretKey.PII_HASHING).getEncoded();

        assertThat(key).hasSize(32);
        assertThat(directory().resolve(ESecretKey.PII_HASHING.fileName())).hasBinaryContent(key);
        assertThat(directory().toFile().list()).containsExactly(ESecretKey.PII_HASHING.fileName());
    }

    @Test
    void keepsTheSameKeyAfterARestart() {
        byte[] first = newStore().key(ESecretKey.PII_HASHING).getEncoded();

        assertThat(newStore().key(ESecretKey.PII_HASHING).getEncoded()).isEqualTo(first);
    }

    @Test
    void usesADifferentKeyForEachPurpose() {
        FileSecretKeyStore store = newStore();

        assertThat(store.key(ESecretKey.PII_HASHING).getEncoded())
            .isNotEqualTo(store.key(ESecretKey.TOKEN_SIGNING).getEncoded());
    }

    @Test
    void letsOnlyTheOwnerReadTheKey() throws IOException {
        assumeTrue(FileSystems.getDefault().supportedFileAttributeViews().contains("posix"));

        newStore().key(ESecretKey.PII_HASHING);

        assertThat(Files.getPosixFilePermissions(directory().resolve(ESecretKey.PII_HASHING.fileName())))
            .isEqualTo(PosixFilePermissions.fromString("rw-------"));
    }

    @Test
    void refusesACorruptedKeyWithoutReplacingIt() throws IOException {
        Path file = Files.createDirectories(directory()).resolve(ESecretKey.PII_HASHING.fileName());
        Files.write(file, new byte[5]);

        assertThatThrownBy(() -> newStore().key(ESecretKey.PII_HASHING))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("corrupted");
        assertThat(file).hasSize(5);
    }

    @Test
    void reportsADirectoryThatCannotBeCreated() throws IOException {
        Files.createFile(directory());

        assertThatThrownBy(() -> newStore().key(ESecretKey.PII_HASHING))
            .isInstanceOf(UncheckedIOException.class);
    }
}
