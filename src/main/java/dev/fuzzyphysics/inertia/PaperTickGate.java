package dev.fuzzyphysics.inertia;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;

import static java.lang.invoke.MethodType.methodType;

/**
 * Paper API-də ayrıca entity-nin tick-ini dayandıran metod yoxdur ({@code setAI(false)} belə entity-ni
 * tick siyahısında saxlayır və NBT-yə yazılır). Ona görə {@code ServerLevel.entityTickList}-ə
 * MethodHandle ilə çatırıq. Bu vəziyyət heç yerdə saxlanılmır: server çöksə belə, növbəti
 * açılışda bütün entity-lər normal tick alır.
 */
public final class PaperTickGate implements TickGate {

    private final MethodHandle getHandle;     // (Entity) -> nms.Entity
    private final MethodHandle level;         // (nms.Entity) -> nms.Level
    private final MethodHandle tickList;      // (nms.Level) -> EntityTickList
    private final MethodHandle add;
    private final MethodHandle remove;
    private final MethodHandle checkDespawn;

    /** @throws ReflectiveOperationException server daxili strukturu gözlənilən kimi deyilsə */
    public PaperTickGate() throws ReflectiveOperationException {
        Class<?> craftEntity = Class.forName("org.bukkit.craftbukkit.entity.CraftEntity");
        Class<?> nmsEntity = Class.forName("net.minecraft.world.entity.Entity");
        Class<?> nmsLevel = Class.forName("net.minecraft.world.level.Level");
        Class<?> serverLevel = Class.forName("net.minecraft.server.level.ServerLevel");
        Class<?> entityTickList = Class.forName("net.minecraft.world.level.entity.EntityTickList");

        MethodHandles.Lookup lookup = MethodHandles.lookup();
        Field listField = serverLevel.getDeclaredField("entityTickList");
        listField.setAccessible(true);

        // Bütün tiplər Object-ə çevrilir ki, invokeExact JIT tərəfindən tam inline olunsun.
        getHandle = lookup.findVirtual(craftEntity, "getHandle", methodType(nmsEntity))
                .asType(methodType(Object.class, Entity.class));
        level = lookup.findVirtual(nmsEntity, "level", methodType(nmsLevel))
                .asType(methodType(Object.class, Object.class));
        tickList = lookup.unreflectGetter(listField).asType(methodType(Object.class, Object.class));
        var listOp = methodType(void.class, Object.class, Object.class);
        add = lookup.findVirtual(entityTickList, "add", methodType(void.class, nmsEntity)).asType(listOp);
        remove = lookup.findVirtual(entityTickList, "remove", methodType(void.class, nmsEntity)).asType(listOp);
        checkDespawn = lookup.findVirtual(nmsEntity, "checkDespawn", methodType(void.class))
                .asType(methodType(void.class, Object.class));
    }

    @Override
    public void suspend(Entity entity) {
        try {
            Object handle = (Object) getHandle.invokeExact(entity);
            remove.invokeExact(listOf(handle), handle);
        } catch (Throwable t) {
            throw new IllegalStateException("Entity tick siyahısından çıxarıla bilmədi", t);
        }
    }

    @Override
    public void resume(Entity entity) {
        // Tick almayan chunk-dakı entity-ni əlavə etmirik: chunk aktivləşəndə server bunu özü edir.
        if (!entity.isValid() || !entity.isTicking()) return;
        try {
            Object handle = (Object) getHandle.invokeExact(entity);
            add.invokeExact(listOf(handle), handle);
        } catch (Throwable t) {
            throw new IllegalStateException("Entity tick siyahısına qaytarıla bilmədi", t);
        }
    }

    @Override
    public void checkDespawn(Mob mob) {
        try {
            Object handle = (Object) getHandle.invokeExact((Entity) mob);
            checkDespawn.invokeExact(handle);
        } catch (Throwable t) {
            throw new IllegalStateException("Despawn yoxlaması alınmadı", t);
        }
    }

    private Object listOf(Object handle) throws Throwable {
        Object world = (Object) level.invokeExact(handle);
        return (Object) tickList.invokeExact(world);
    }
}
