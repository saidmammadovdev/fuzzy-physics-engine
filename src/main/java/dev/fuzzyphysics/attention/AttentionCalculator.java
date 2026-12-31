package dev.fuzzyphysics.attention;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Oyunçu mövqelərini tick-də bir dəfə oxuyub ən yaxın oyunçuya olan məsafəni və {@code w} balını verir.
 * Koordinatlar düz massivdə saxlanılır ki, minlərlə entity üçün Location obyekti yaranmasın.
 */
public final class AttentionCalculator {

    private static final double[] NO_PLAYERS = {};

    private final AttentionCurve curve;
    private final Map<UUID, double[]> playersByWorld = new HashMap<>();

    public AttentionCalculator(AttentionCurve curve) {
        this.curve = curve;
    }

    /** Hər tick-in əvvəlində çağırılır. */
    public void refresh(Server server) {
        playersByWorld.clear();
        for (var world : server.getWorlds()) {
            List<Player> players = world.getPlayers();
            if (players.isEmpty()) continue;
            double[] coords = new double[players.size() * 3];
            int i = 0;
            for (Player player : players) {
                Location at = player.getLocation();
                coords[i++] = at.getX();
                coords[i++] = at.getY();
                coords[i++] = at.getZ();
            }
            playersByWorld.put(world.getUID(), coords);
        }
    }

    /** Nöqtənin balı; dünyada oyunçu yoxdursa 0.0. */
    public double score(UUID world, double x, double y, double z) {
        return curve.score(Math.sqrt(nearestSquared(world, x, y, z, x, y, z)));
    }

    /**
     * Mərminin bu tick-də keçəcəyi parça hər hansı oyunçunun tam fizika radiusuna girirmi?
     * Yalnız son nöqtəni yoxlamaq olmaz: sürətli ox oyunçunun yanından bir tick-ə keçə bilər.
     */
    public boolean needsFullPhysics(UUID world, double x0, double y0, double z0, double x1, double y1, double z1) {
        double radius = curve.fullPhysicsRadius();
        return nearestSquared(world, x0, y0, z0, x1, y1, z1) <= radius * radius;
    }

    private double nearestSquared(UUID world, double x0, double y0, double z0, double x1, double y1, double z1) {
        double[] p = playersByWorld.getOrDefault(world, NO_PLAYERS);
        double best = Double.POSITIVE_INFINITY;
        for (int i = 0; i < p.length; i += 3) {
            best = Math.min(best, SegmentMath.distanceSquared(p[i], p[i + 1], p[i + 2], x0, y0, z0, x1, y1, z1));
        }
        return best;
    }
}
