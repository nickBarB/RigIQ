package io.github.nickbarb.rigiq.model;

import java.time.LocalDate;

public record Rig(String id, String name, Passport passport, String crewId,
                  WorkStage stage, LocalDate stageSince, RigState state, LocalDate stateSince,
                  String reason, Site location, String movementId) {
    public record Passport(String inventoryNumber, String serialNumber, String model, String manufacturer,
                           int manufactureYear, int loadCapacityT, int nominalDepthM, RigType rigType) {}

    public enum RigType { ECHELON }

    public enum WorkStage {
        DRILLING("Бурение"), RIG_UP("Монтаж"), RIG_DOWN("Демонтаж"),
        SKIDDING("Движка"), RELOCATING("Переезд");

        public final String label;

        WorkStage(String label) {
            this.label = label;
        }

        public boolean isMovement() {
            return this == SKIDDING || this == RELOCATING;
        }
    }

    public enum RigState {
        OPERATING("В работе"), STANDBY("Ожидание"), REPAIR("Ремонт"),
        MAINTENANCE("Техническое обслуживание"), EMERGENCY("Аварийная остановка"), CONSERVATION("Консервация");

        public final String label;

        RigState(String label) {
            this.label = label;
        }
    }
}
