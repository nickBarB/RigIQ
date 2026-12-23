package io.github.nickbarb.rigiq.model;

import java.time.LocalDate;

public record Site(String wellId, String padId, String baseName) {
    public record Field(String id, String name) {}

    public record Pad(String id, String fieldId, String number) {}

    public record Well(String id, String padId, String number, int targetDepthM, Progress progress) {}

    public record Progress(int currentDepthM, int dailyMeters, LocalDate startedOn, LocalDate plannedEndOn) {}
}
