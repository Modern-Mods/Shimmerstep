package modernmods.Shimmerstep.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TrailHistoryTest {
    @Test
    void samplesMovementAndSkipsTinySteps() {
        TrailHistory history = new TrailHistory(new TrailConfig(2.0D, 32.0D, 100, 200L));
        assertTrue(history.record("minecraft:overworld", 0, 64, 0, 0));
        assertFalse(history.record("minecraft:overworld", 1, 64, 0, 1));
        assertTrue(history.record("minecraft:overworld", 2.1, 64, 0, 2));
        assertEquals(2, history.snapshot("minecraft:overworld", 2).points().size());
    }

    @Test
    void keepsDimensionsSeparate() {
        TrailHistory history = new TrailHistory(TrailConfig.DEFAULT);
        history.record("minecraft:overworld", 0, 64, 0, 0);
        history.record("minecraft:the_nether", 0, 64, 0, 0);
        assertEquals(1, history.snapshot("minecraft:overworld", 0).points().size());
        assertEquals(1, history.snapshot("minecraft:the_nether", 0).points().size());
    }

    @Test
    void createsNewSegmentAfterLargeJump() {
        TrailHistory history = new TrailHistory(new TrailConfig(2.0D, 10.0D, 100, 200L));
        history.record("minecraft:overworld", 0, 64, 0, 0);
        history.record("minecraft:overworld", 30, 64, 0, 1);
        var points = history.snapshot("minecraft:overworld", 1).points();
        assertNotEquals(points.get(0).segmentId(), points.get(1).segmentId());
    }

    @Test
    void restoresUnexpiredPointsAndExposesTravelDirection() {
        TrailHistory history = new TrailHistory(new TrailConfig(2.0D, 10.0D, 100, 200L));
        history.restore(new TrailSnapshot("minecraft:overworld", java.util.List.of(
                new TrailPoint(0, 64, 0, 80, 1),
                new TrailPoint(3, 64, 0, 90, 1))), 100);

        var points = TrailInterpolator.interpolate(history.snapshot("minecraft:overworld", 100), 2.0D, 100, 200L);
        assertEquals(1.0D, points.get(0).directionX(), 0.0001D);
        assertEquals(0.0D, points.get(0).directionZ(), 0.0001D);
    }
}
