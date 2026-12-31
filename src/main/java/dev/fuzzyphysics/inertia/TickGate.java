package dev.fuzzyphysics.inertia;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;

/** Bir entity-nin server tick-ini söndürüb-yandıran giriş nöqtəsi. */
public interface TickGate {

    /** Entity-ni tick siyahısından çıxarır. Təkrar çağırmaq təhlükəsizdir. */
    void suspend(Entity entity);

    /** Entity-ni tick siyahısına qaytarır. Təkrar çağırmaq təhlükəsizdir. */
    void resume(Entity entity);

    /** Vanilla despawn qaydasını bir dəfə tətbiq edir (mob yox ola bilər). */
    void checkDespawn(Mob mob);
}
