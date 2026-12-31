package dev.fuzzyphysics.inertia;

import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Egg;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Snowball;
import org.bukkit.entity.ThrownExpBottle;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.entity.Trident;

/**
 * Proqnozlaşdırıla bilən mərmilərin vanilla ballistika sabitləri.
 * Öz-özünə sürətlənən və ya hədəf izləyənlər (fireball, shulker bullet, firework), həmçinin
 * oyunçunu teleport edən ender pearl qəsdən kənarda saxlanılıb.
 */
enum Ballistics {
    ARROW(0.05), THROWABLE(0.03), POTION(0.05), EXP_BOTTLE(0.07);

    /** Havada hər tick sürətin vurulduğu əmsal. */
    static final double DRAG = 0.99;
    private static final double MIN_SPEED_SQUARED = 0.01;

    final double gravity;

    Ballistics(double gravity) {
        this.gravity = gravity;
    }

    /** @return uyğun profil və ya entity proqnozlaşdırılmırsa {@code null} */
    static Ballistics of(Entity entity) {
        return switch (entity) {
            case AbstractArrow ignored -> ARROW; // Trident də AbstractArrow-dur
            case Snowball ignored -> THROWABLE;
            case Egg ignored -> THROWABLE;
            case ThrownPotion ignored -> POTION;
            case ThrownExpBottle ignored -> EXP_BOTTLE;
            default -> null;
        };
    }

    /** Mərmi hazırda sadə ballistik uçuşdadırmı? */
    static boolean inFreeFlight(Projectile projectile) {
        if (projectile instanceof AbstractArrow arrow && (arrow.isInBlock() || arrow.hasNoPhysics())) return false;
        // Loyalty trident sahibinə qayıda bilər, bu hərəkət ballistik deyil.
        if (projectile instanceof Trident trident && trident.getLoyaltyLevel() > 0) return false;
        return !projectile.isInWater() && projectile.getVelocity().lengthSquared() > MIN_SPEED_SQUARED;
    }
}
