package dev.fuzzyphysics.inertia;

import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Projectile;

import java.util.Set;

/**
 * Yuxudakı entity-lərin tick-siz uçotu. Onsuz item-lər heç vaxt yox olmaz, düşmən moblar isə
 * mob limitini əbədi doldurub oyunçu ətrafında spawn-ı dayandırardı.
 */
final class DormantUpkeep {

    /** Bu yaşdan sonra item vanilla-ya qaytarılır ki, 6000-də özü (event ilə birlikdə) yox olsun. */
    private static final int ITEM_RELEASE_AGE = 5_900;
    /** Havada donmuş mərmi bu müddətdən sonra normal uçuşa buraxılır və vanilla qaydası ilə yox olur. */
    private static final int PROJECTILE_RELEASE_TICKS = 1_200;
    /** Vanilla yalnız bu qədər tick fəaliyyətsizlikdən sonra təsadüfi despawn yoxlayır. */
    private static final int RANDOM_DESPAWN_AFTER = 600;

    private final TickGate gate;
    private final Set<EntityType> exemptTypes;

    DormantUpkeep(TickGate gate, Set<EntityType> exemptTypes) {
        this.gate = gate;
        this.exemptTypes = exemptTypes;
    }

    boolean maySleep(TrackedEntity tracked) {
        Entity entity = tracked.entity;
        if (exemptTypes.contains(entity.getType()) || entity.isInsideVehicle() || !entity.isEmpty()) return false;
        return switch (entity) {
            case Mob mob -> !mob.isDead() && !mob.isLeashed();
            case Item item -> item.getTicksLived() < ITEM_RELEASE_AGE;
            case Projectile projectile -> tracked.dormantTicks < PROJECTILE_RELEASE_TICKS
                    && Ballistics.inFreeFlight(projectile);
            default -> false;
        };
    }

    /** Son uçotdan keçən tick-ləri bir dəfəyə tətbiq edir. */
    void settle(TrackedEntity tracked, int now) {
        int elapsed = now - tracked.lastUpkeep;
        if (elapsed <= 0) return;
        tracked.lastUpkeep = now;
        tracked.dormantTicks += elapsed;

        if (tracked.entity instanceof Item item) {
            if (!item.isUnlimitedLifetime()) item.setTicksLived(item.getTicksLived() + elapsed);
        } else if (tracked.entity instanceof Mob mob) {
            int idle = mob.getNoActionTicks() + elapsed;
            mob.setNoActionTicks(idle);
            // Təsadüfi despawn hər tick 1/800 şansdır, ona görə keçən hər tick üçün bir cəhd edilir.
            int rolls = idle > RANDOM_DESPAWN_AFTER ? elapsed : 1;
            for (int i = 0; i < rolls && mob.isValid(); i++) gate.checkDespawn(mob);
        }
    }
}
