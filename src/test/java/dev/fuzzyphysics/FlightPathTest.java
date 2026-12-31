package dev.fuzzyphysics;

import dev.fuzzyphysics.inertia.FlightPath;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FlightPathTest {

    @Test
    void matchesVanillaArrowRecurrence() {
        FlightPath path = new FlightPath(9, 0.05, 0.99, 0, 100, 0, 3, 0.5, -1);
        double x = 0, y = 100, z = 0, vx = 3, vy = 0.5, vz = -1;
        while (!path.finished()) {
            path.step();
            x += vx; y += vy; z += vz;
            vx *= 0.99; vy = vy * 0.99 - 0.05; vz *= 0.99;
        }
        assertEquals(9, path.steps());
        assertEquals(x, path.x(9), 1e-9);
        assertEquals(y, path.y(9), 1e-9);
        assertEquals(z, path.z(9), 1e-9);
        assertEquals(vy, path.vy(9), 1e-9);
        assertThrows(IllegalStateException.class, path::step);
    }

    @Test
    void withoutForcesItIsPlainVelocityTimesTime() {
        FlightPath path = new FlightPath(4, 0, 1, 1, 2, 3, 0.5, 0, 2);
        while (!path.finished()) path.step();
        assertEquals(3.0, path.x(4), 1e-9);
        assertEquals(11.0, path.z(4), 1e-9);
    }
}
