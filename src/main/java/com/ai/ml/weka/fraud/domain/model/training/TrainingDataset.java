package com.ai.ml.weka.fraud.domain.model.training;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public record TrainingDataset(String source, List<TrainingExample> examples) {
    public TrainingDataset {
        Objects.requireNonNull(source, "Source is required!");
        examples = List.copyOf(examples);
    }

    public String checksum() {
        String content = this.examples.stream()
            .map(TrainingDataset::toLine)
            .collect(Collectors.joining("\n"));
        return HexFormat.of().formatHex(sha256().digest(content.getBytes(StandardCharsets.UTF_8)));
    }

    private static String toLine(TrainingExample example) {
        return String.join(",",
            String.valueOf(example.transaction().amount()),
            String.valueOf(example.transaction().origin()),
            String.valueOf(example.isFraud()));
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available!", ex);
        }
    }
}
