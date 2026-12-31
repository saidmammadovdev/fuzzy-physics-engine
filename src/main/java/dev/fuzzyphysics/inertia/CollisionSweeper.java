package dev.fuzzyphysics.inertia;

import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Projectile;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.UUID;

/**
 * Proqnoz pəncərəsi bitəndə keçilmiş yolu bir neçə uzun şüa ilə yoxlayır ki, mərmi divardan
 * və ya mobdan "tunel" keçməsin. Toqquşma tapılanda mərmi hədəfin bir az qabağına qoyulur və
 * zərbəni vanilla özü hesablayır — zərər, event-lər və effektlər olduğu kimi qalır.
 * Su səthi də proqnozu dayandırır, çünki suda müqavimət fərqlidir.
 */
final class CollisionSweeper {

    /** Bir şüanın əhatə etdiyi tick sayı. 4 tick-də parabolanın vətərdən yayınması ≈ 0.1 blokdur. */
    private static final int TICKS_PER_RAY = 4;
    /** Vanilla mərmi toqquşmasında hitbox-un genişləndirilməsi. */
    private static final double HITBOX_INFLATION = 0.3;
    private static final double BACK_OFF = 0.25;

    private CollisionSweeper() {}

    /** Mərminin yerləşdirilməli olduğu mövqe və sürət. */
    record Outcome(Vector position, Vector velocity) {}

    static Outcome sweep(Projectile projectile, FlightPath path) {
        World world = projectile.getWorld();
        UUID shooter = projectile.getOwnerUniqueId();

        for (int from = 0; from < path.steps(); from += TICKS_PER_RAY) {
            int to = Math.min(from + TICKS_PER_RAY, path.steps());
            Vector start = new Vector(path.x(from), path.y(from), path.z(from));
            Vector direction = new Vector(path.x(to), path.y(to), path.z(to)).subtract(start);
            double length = direction.length();
            if (length < 1.0E-6) continue;
            direction.multiply(1.0 / length);

            RayTraceResult hit = world.rayTrace(
                    new Location(world, start.getX(), start.getY(), start.getZ()), direction, length,
                    FluidCollisionMode.ALWAYS, true, HITBOX_INFLATION,
                    e -> e instanceof LivingEntity && !e.isDead() && !e.getUniqueId().equals(shooter));
            if (hit != null) {
                double travelled = hit.getHitPosition().distance(start);
                Vector position = start.add(direction.multiply(Math.max(0.0, travelled - BACK_OFF)));
                return new Outcome(position, new Vector(path.vx(from), path.vy(from), path.vz(from)));
            }
        }
        int last = path.steps();
        return new Outcome(
                new Vector(path.x(last), path.y(last), path.z(last)),
                new Vector(path.vx(last), path.vy(last), path.vz(last)));
    }
}
