package io.github.nickbarb.rigiq.model;

import java.util.Map;

public record DemoSnapshot(Map<String, Site.Field> fields, Map<String, Site.Pad> pads,
                           Map<String, Site.Well> wells, Map<String, Crew> crews,
                           Map<String, Rig> rigs, Map<String, Operation> operations,
                           Performance performance) {
    public record Crew(String id, String name) {}

    public Site.Pad padOf(Site site) {
        String padId = site.wellId() == null ? site.padId() : wells.get(site.wellId()).padId();
        return padId == null ? null : pads.get(padId);
    }
}
