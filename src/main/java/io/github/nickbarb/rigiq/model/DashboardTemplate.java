package io.github.nickbarb.rigiq.model;

import java.util.HashSet;
import java.util.List;

public record DashboardTemplate(String id, String title, List<Slot> widgets) {
    public DashboardTemplate {
        widgets = List.copyOf(widgets);
        var ids = new HashSet<String>();
        for (int i = 0; i < widgets.size(); i++) {
            Slot slot = widgets.get(i);
            if (!slot.supports(id)) {
                throw new IllegalArgumentException("Unsupported widget " + slot.id() + " in " + id);
            }
            if (!ids.add(slot.id()) || widgets.subList(0, i).stream()
                    .anyMatch(other -> other.layout().overlaps(slot.layout()))) {
                throw new IllegalArgumentException(id + ": duplicate or overlapping widget " + slot.id());
            }
        }
    }

    public record Slot(String id, String type, String title, Layout layout) {
        boolean supports(String dashboard) {
            return switch (id) {
                case "meters" -> dashboard.equals("performance") || dashboard.equals("rig");
                case "monthly-drilling", "time-balance" -> !dashboard.equals("movements");
                case "rigs" -> !dashboard.equals("rig");
                case "position" -> dashboard.equals("rig");
                case "operations" -> dashboard.equals("movements");
                default -> dashboard.equals("fleet");
            };
        }

        public Slot {
            String expected = switch (id) {
                case "total-rigs", "daily-meters", "month-meters", "ytd-meters", "leader", "meters" -> "metric";
                case "stage-counts" -> "stage_counts";
                case "monthly-drilling" -> "bar";
                case "rig-states", "time-balance" -> "donut";
                case "rigs" -> "rig_table";
                case "position" -> "rig_card";
                case "operations" -> "table";
                default -> throw new IllegalArgumentException("Unknown widget " + id);
            };
            if (!expected.equals(type) || layout == null || title == null || title.isBlank()) {
                throw new IllegalArgumentException("Invalid widget " + id);
            }
        }
    }

    public record Layout(int x, int y, int w, int h) {
        public Layout {
            if (x < 0 || y < 0 || w <= 0 || h <= 0 || x + w > 12) {
                throw new IllegalArgumentException("Invalid dashboard layout");
            }
        }

        boolean overlaps(Layout other) {
            return x < other.x + other.w && other.x < x + w && y < other.y + other.h && other.y < y + h;
        }
    }
}
