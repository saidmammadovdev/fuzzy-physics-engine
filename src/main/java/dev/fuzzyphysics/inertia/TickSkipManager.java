package dev.fuzzyphysics.inertia;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import dev.fuzzyphysics.attention.AttentionCalculator;
import dev.fuzzyphysics.attention.AttentionCurve;
import dev.fuzzyphysics.attention.Zone;
import dev.fuzzyphysics.config.FuzzyConfig;
import dev.fuzzyphysics.metrics.EngineMetrics;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.util.Vector;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hər entity üçün "bu tick tam hesablansınmı?" qərarını verir.
 * Bukkit scheduler dünyaların tick-indən əvvəl işlədiyi üçün buradakı qərar elə həmin tick-ə aiddir.
 */
public final class TickSkipManager implements Listener {

    private static final int AWAKE_AFTER_DAMAGE = 40;

    private final Server server;
    private final FuzzyConfig config;
    private final AttentionCalculator attention;
    private final EngineMetrics metrics;
    private final TickGate gate;
    private final DormantUpkeep upkeep;

    /** Entity silinməsi (despawn) dövrün içində baş verə bilər, ona görə weakly-consistent xəritə lazımdır. */
    private final Map<Integer, TrackedEntity> tracked = new ConcurrentHashMap<>();
    private int tick;
    private boolean rescoreAll = true;
    private boolean paused;

    public TickSkipManager(Server server, FuzzyConfig config, EngineMetrics metrics, TickGate gate) {
        this.server = server;
        this.config = config;
        this.attention = new AttentionCalculator(config.curve());
        this.metrics = metrics;
        this.gate = gate;
        this.upkeep = new DormantUpkeep(gate, config.exemptTypes());
    }

    /** Plugin işə düşəndə artıq yüklənmiş entity-ləri götürür. */
    public void start() {
        for (World world : server.getWorlds()) world.getEntities().forEach(this::track);
    }

    /** Bütün entity-ləri vanilla simulyasiyasına qaytarır. */
    public void stop() {
        tracked.values().forEach(this::wake);
        tracked.clear();
    }

    /** Benchmark üçün: sistemi müvəqqəti söndürür, izləmə davam edir. */
    public void setPaused(boolean paused) {
        this.paused = paused;
        if (paused) tracked.values().forEach(this::wake);
        rescoreAll = true;
    }

    public void tick() {
        if (paused) return; // ölçmə zamanı ortalamalar pozulmasın
        long startedAt = System.nanoTime();
        tick++;
        attention.refresh(server);

        int predicted = 0;
        int dormant = 0;
        for (TrackedEntity t : tracked.values()) {
            if (t.flight != null) {
                advance(t);
            } else if (rescoreAll || isActiveProjectile(t) || (t.suspended && tick < t.awakeUntil)
                    || (t.entity.getEntityId() + tick) % config.rescoreInterval() == 0) {
                rescore(t);
            }
            if (t.flight != null) predicted++;
            else if (t.suspended) dormant++;
        }
        rescoreAll = false;
        metrics.recordTick(predicted, dormant, System.nanoTime() - startedAt);
    }

    /** Zonalar üzrə say, {@link Zone#ordinal()} indeksi ilə. */
    public int[] countZones() {
        int[] counts = new int[Zone.values().length];
        for (TrackedEntity t : tracked.values()) counts[t.zone.ordinal()]++;
        return counts;
    }

    // ---------------------------------------------------------------- qərar

    /** Uçan mərmi bir neçə tick-ə zonanı keçə bilər, ona görə balı hər tick yenilənir. */
    private static boolean isActiveProjectile(TrackedEntity t) {
        return t.ballistics != null && !t.suspended;
    }

    private void rescore(TrackedEntity t) {
        Entity e = t.entity;
        if (!e.isValid()) return; // EntityRemoveFromWorldEvent onu xəritədən çıxaracaq
        double w = attention.score(e.getWorld().getUID(), e.getX(), e.getY(), e.getZ());
        t.zone = Zone.of(w);

        if (tick < t.awakeUntil || !e.isTicking()) {
            wake(t);
            return;
        }
        switch (t.zone) {
            case SHARP -> wake(t);
            case FUZZY -> {
                wake(t);
                if (config.inertiaEnabled() && t.ballistics != null) beginPrediction(t, AttentionCurve.skipTicks(w));
            }
            case DORMANT -> {
                if (config.dormancyEnabled()) sleep(t);
            }
        }
    }

    private void sleep(TrackedEntity t) {
        if (t.suspended) {
            upkeep.settle(t, tick);
            if (!t.entity.isValid()) return;
        } else {
            t.lastUpkeep = tick;
        }
        if (upkeep.maySleep(t)) {
            // Chunk statusu dəyişəndə server entity-ni siyahıya özü qaytara bilər; təkrar çıxarmaq bunu düzəldir.
            gate.suspend(t.entity);
            t.suspended = true;
        } else {
            wake(t);
        }
    }

    private void wake(TrackedEntity t) {
        if (!t.suspended) return;
        if (t.flight != null) {
            commit(t);
        } else {
            upkeep.settle(t, tick);
        }
        t.suspended = false;
        gate.resume(t.entity);
    }

    // ---------------------------------------------------------------- proqnoz

    /** {@code skipTicks} dövrünün ilk (skipTicks - 1) tick-i proqnozlaşdırılır, sonuncusu tam hesablanır. */
    private void beginPrediction(TrackedEntity t, int skipTicks) {
        Projectile p = (Projectile) t.entity;
        if (skipTicks <= 1 || !Ballistics.inFreeFlight(p)) return;
        Vector v = p.getVelocity();
        t.flight = new FlightPath(skipTicks - 1, p.hasGravity() ? t.ballistics.gravity : 0.0, Ballistics.DRAG,
                p.getX(), p.getY(), p.getZ(), v.getX(), v.getY(), v.getZ());
        t.suspended = true;
        gate.suspend(p);
        advance(t);
    }

    private void advance(TrackedEntity t) {
        FlightPath path = t.flight;
        if (path.finished() || mustResolveNow(t.entity, path)) {
            wake(t);
        } else {
            path.step();
        }
    }

    /** Növbəti addım oyunçuya yaxınlaşırsa və ya yüklənməmiş chunk-a keçirsə, proqnoz elə indi kəsilir. */
    private boolean mustResolveNow(Entity e, FlightPath path) {
        int i = path.steps();
        double nx = path.nextX(), ny = path.nextY(), nz = path.nextZ();
        World world = e.getWorld();
        return !world.isChunkLoaded((int) Math.floor(nx) >> 4, (int) Math.floor(nz) >> 4)
                || attention.needsFullPhysics(world.getUID(), path.x(i), path.y(i), path.z(i), nx, ny, nz);
    }

    /** Proqnozun nəticəsini toqquşma yoxlamasından keçirib real entity-yə yazır. */
    private void commit(TrackedEntity t) {
        FlightPath path = t.flight;
        t.flight = null;
        Projectile p = (Projectile) t.entity;
        if (path.steps() == 0 || !p.isValid() || movedExternally(p, path)) return;

        CollisionSweeper.Outcome outcome = CollisionSweeper.sweep(p, path);
        Location to = p.getLocation();
        to.setX(outcome.position().getX());
        to.setY(outcome.position().getY());
        to.setZ(outcome.position().getZ());
        if (!p.teleport(to)) return;
        p.setVelocity(outcome.velocity());
        addAge(p, path.steps());
    }

    /** Vanilla mərminin hitbox payını yaşına görə böyüdür; yaş artmasa, proqnozlaşdırılan ox moba dəyməzdi. */
    private static void addAge(Projectile p, int ticks) {
        // Oxlarda setTicksLived yerdə qalma sayğacını da dəyişir, onu olduğu kimi saxlayırıq.
        int groundLife = p instanceof AbstractArrow arrow ? arrow.getLifetimeTicks() : 0;
        p.setTicksLived(p.getTicksLived() + ticks);
        if (p instanceof AbstractArrow arrow) arrow.setLifetimeTicks(groundLife);
    }

    /** Başqa plugin və ya partlayış mərmini dəyişibsə, bizim proqnoz artıq etibarsızdır. */
    private static boolean movedExternally(Projectile p, FlightPath path) {
        Vector v = p.getVelocity();
        double dx = p.getX() - path.x(0), dy = p.getY() - path.y(0), dz = p.getZ() - path.z(0);
        double dvx = v.getX() - path.vx(0), dvy = v.getY() - path.vy(0), dvz = v.getZ() - path.vz(0);
        return dx * dx + dy * dy + dz * dz + dvx * dvx + dvy * dvy + dvz * dvz > 1.0E-6;
    }

    // ---------------------------------------------------------------- event-lər

    private void track(Entity entity) {
        Ballistics ballistics = Ballistics.of(entity);
        if (ballistics != null || entity instanceof Mob || entity instanceof Item) {
            tracked.put(entity.getEntityId(), new TrackedEntity(entity, ballistics));
        }
    }

    @EventHandler
    public void onAdd(EntityAddToWorldEvent event) {
        track(event.getEntity());
    }

    @EventHandler
    public void onRemove(EntityRemoveFromWorldEvent event) {
        tracked.remove(event.getEntity().getEntityId());
    }

    /** Zərər alan yuxudakı mob oyanır — əks halda ölüm animasiyası və drop-lar tamamlanmazdı. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        TrackedEntity t = tracked.get(event.getEntity().getEntityId());
        if (t != null) t.awakeUntil = tick + AWAKE_AFTER_DAMAGE; // növbəti tick-də rescore onu oyadır
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        rescoreAll = true;
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        rescoreAll = true;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        rescoreAll = true;
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        rescoreAll = true;
    }
}
