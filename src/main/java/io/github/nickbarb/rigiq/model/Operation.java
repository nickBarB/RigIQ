package io.github.nickbarb.rigiq.model;

import java.time.OffsetDateTime;

public record Operation(String id, String rigId, Rig.WorkStage stage, OffsetDateTime startedAt,
                        OffsetDateTime endedAt, Site from, Site to, Site site) {}
