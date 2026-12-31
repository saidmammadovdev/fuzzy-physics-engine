package dev.fuzzyphysics.inertia;

import dev.fuzzyphysics.attention.Zone;
import org.bukkit.entity.Entity;

/** İzlənən entity-nin işçi vəziyyəti. Yalnız əsas thread-dən dəyişdirilir. */
final class TrackedEntity {

    final Entity entity;
    /** Mərmi deyilsə {@code null}. */
    final Ballistics ballistics;

    Zone zone = Zone.SHARP;
    boolean suspended;
    /** Aktiv proqnoz pəncərəsi; yoxdursa {@code null}. */
    FlightPath flight;
    /** Bu tick-ə qədər entity tam fizikada qalır (məsələn, zərər alandan sonra). */
    int awakeUntil;
    /** Dormant vəziyyətdə yaş/despawn uçotunun son aparıldığı tick. */
    int lastUpkeep;
    /** Dormant zonada cəmi neçə tick dayanıb (mərmilər üçün hədd var). */
    int dormantTicks;

    TrackedEntity(Entity entity, Ballistics ballistics) {
        this.entity = entity;
        this.ballistics = ballistics;
    }
}
