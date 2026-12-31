package dev.fuzzyphysics.inertia;

/**
 * Atlanan tick-lər üçün trayektoriya: {@code pos = pos + velocity * Δt} (Δt = 1 tick).
 * Hər addımdan sonra sürətə müqavimət və qravitasiya tətbiq olunur ki, 9 tick-lik atlamada
 * nəticə vanilla uçuşundan yayınmasın. Bütün nöqtələr sonrakı toqquşma yoxlaması üçün saxlanılır.
 */
public final class FlightPath {

    private final double gravity;
    private final double drag;
    /** Hər nöqtə üçün x, y, z, vx, vy, vz. */
    private final double[] points;
    private final int plannedSteps;
    private int steps;

    public FlightPath(int plannedSteps, double gravity, double drag,
                      double x, double y, double z, double vx, double vy, double vz) {
        this.plannedSteps = plannedSteps;
        this.gravity = gravity;
        this.drag = drag;
        this.points = new double[(plannedSteps + 1) * 6];
        write(0, x, y, z, vx, vy, vz);
    }

    public boolean finished() {
        return steps >= plannedSteps;
    }

    public int steps() {
        return steps;
    }

    /** Növbəti tick-in mövqeyi, addım atılmadan. */
    public double nextX() { return x(steps) + vx(steps); }
    public double nextY() { return y(steps) + vy(steps); }
    public double nextZ() { return z(steps) + vz(steps); }

    public void step() {
        if (finished()) throw new IllegalStateException("Proqnoz pəncərəsi bitib");
        write(steps + 1, nextX(), nextY(), nextZ(),
                vx(steps) * drag, vy(steps) * drag - gravity, vz(steps) * drag);
        steps++;
    }

    public double x(int i) { return points[i * 6]; }
    public double y(int i) { return points[i * 6 + 1]; }
    public double z(int i) { return points[i * 6 + 2]; }
    public double vx(int i) { return points[i * 6 + 3]; }
    public double vy(int i) { return points[i * 6 + 4]; }
    public double vz(int i) { return points[i * 6 + 5]; }

    private void write(int i, double... values) {
        System.arraycopy(values, 0, points, i * 6, 6);
    }
}
