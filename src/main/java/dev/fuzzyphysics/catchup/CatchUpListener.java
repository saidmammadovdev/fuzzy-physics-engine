package dev.fuzzyphysics.catchup;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;

/** Chunk event-lərini {@link CatchUpService}-ə ötürür. Entity-lər chunk-dan ayrı yüklənir və yazılır. */
public final class CatchUpListener implements Listener {

    private final CatchUpService service;

    public CatchUpListener(CatchUpService service) {
        this.service = service;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkUnload(ChunkUnloadEvent event) {
        if (event.isSaveChunk()) service.onUnloaded(event.getChunk());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkLoad(ChunkLoadEvent event) {
        if (!event.isNewChunk()) service.onLoaded(event.getChunk());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntitiesUnload(EntitiesUnloadEvent event) {
        service.onEntitiesUnloaded(event.getEntities());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        service.onEntitiesLoaded(event.getEntities(),
                event.getWorld().getName() + " chunk " + event.getChunk().getX() + "," + event.getChunk().getZ());
    }
}
