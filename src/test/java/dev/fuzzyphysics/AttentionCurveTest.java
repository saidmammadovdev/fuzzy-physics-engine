package dev.fuzzyphysics;

import dev.fuzzyphysics.attention.AttentionCurve;
import dev.fuzzyphysics.attention.SegmentMath;
import dev.fuzzyphysics.attention.Zone;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AttentionCurveTest {

    private final AttentionCurve curve = new AttentionCurve(32, 80, 10);

    @Test
    void zoneBoundaries() {
        assertEquals(1.0, curve.score(0));
        assertEquals(1.0, curve.score(32));
        assertEquals(0.0, curve.score(80));
        assertEquals(0.0, curve.score(Double.POSITIVE_INFINITY));
        assertEquals(Zone.FUZZY, Zone.of(curve.score(32.01)));
        assertEquals(Zone.FUZZY, Zone.of(curve.score(79.99)));
    }

    @Test
    void fuzzyZoneFallsMonotonicallyInsideItsRange() {
        double previous = 0.9;
        for (double d = 32.1; d < 80; d += 0.1) {
            double w = curve.score(d);
            assertTrue(w > 0.2 && w < 0.9 && w < previous, "d=" + d + " w=" + w);
            previous = w;
        }
    }

    @Test
    void skipTicksFormula() {
        assertEquals(1, AttentionCurve.skipTicks(1.0));
        assertEquals(1, AttentionCurve.skipTicks(0.9));
        assertEquals(5, AttentionCurve.skipTicks(0.5));
        assertEquals(8, AttentionCurve.skipTicks(0.2));
        assertEquals(10, AttentionCurve.skipTicks(0.0));
    }

    @Test
    void segmentPassingByPlayerIsDetected() {
        // Hər iki uc 20 blok uzaqdadır, amma yol oyunçunun 1 blok yanından keçir.
        assertEquals(1.0, SegmentMath.distanceSquared(0, 1, 0, -20, 0, 0, 20, 0, 0), 1e-9);
        assertEquals(25.0, SegmentMath.distanceSquared(3, 4, 0, 0, 0, 0, 0, 0, 0), 1e-9);
    }
}
