package io.github.nickbarb.rigiq.service;

import io.github.nickbarb.rigiq.api.dto.Dashboard.MovementView;
import io.github.nickbarb.rigiq.api.dto.Dashboard.RigRow;
import io.github.nickbarb.rigiq.api.dto.Dashboard.SiteView;
import io.github.nickbarb.rigiq.model.Rig.RigState;
import io.github.nickbarb.rigiq.model.Rig.WorkStage;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FleetFilterTest {
    @Test
    void relocationChangesFieldOnlyUponArrival() {
        var origin = new SiteView("north", "Северный склон", "north-15", "15", null, null, null);
        var destination = new SiteView("east", "Восточный купол", "east-8", "8", null, null, null);
        var route = new MovementView(origin, destination, OffsetDateTime.parse("2026-06-20T10:00+05:00"), null, null);
        var moving = rig(WorkStage.RELOCATING, null, route);
        var arrived = rig(WorkStage.RIG_UP, destination, null);
        var north = new FleetFilter("north", null, null);
        var east = new FleetFilter("east", null, null);

        assertTrue(north.matches(moving));
        assertFalse(east.matches(moving));
        assertFalse(north.matches(arrived));
        assertTrue(east.matches(arrived));
    }

    private RigRow rig(WorkStage stage, SiteView location, MovementView route) {
        return new RigRow("BU-01", "БУ-01", stage, RigState.OPERATING, location, route,
                0, 0, 0, 0, 0, null, null);
    }
}
