package dev.fuzzyphysics.attention;

/** Nöqtə ilə parça arasındakı məsafə. */
public final class SegmentMath {

    private SegmentMath() {}

    public static double distanceSquared(double px, double py, double pz,
                                         double x0, double y0, double z0,
                                         double x1, double y1, double z1) {
        double dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        double lengthSq = dx * dx + dy * dy + dz * dz;
        double t = lengthSq == 0.0 ? 0.0
                : Math.clamp(((px - x0) * dx + (py - y0) * dy + (pz - z0) * dz) / lengthSq, 0.0, 1.0);
        double ex = x0 + t * dx - px, ey = y0 + t * dy - py, ez = z0 + t * dz - pz;
        return ex * ex + ey * ey + ez * ez;
    }
}
