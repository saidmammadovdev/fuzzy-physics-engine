package dev.fuzzyphysics;

import dev.fuzzyphysics.catchup.CatchUpListener;
import dev.fuzzyphysics.catchup.CatchUpService;
import dev.fuzzyphysics.command.FuzzyCommand;
import dev.fuzzyphysics.config.FuzzyConfig;
import dev.fuzzyphysics.inertia.PaperTickGate;
import dev.fuzzyphysics.inertia.TickSkipManager;
import dev.fuzzyphysics.metrics.Calibrator;
import dev.fuzzyphysics.metrics.EngineMetrics;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;
import java.util.logging.Level;

/** Modulları konfiqurasiyaya uyğun qurub bir-birinə bağlayır. */
public final class FuzzyPhysicsPlugin extends JavaPlugin {

    private EngineMetrics metrics;
    private TickSkipManager tickSkip;  // modul sönülüdürsə null
    private Calibrator calibrator;     // tickSkip ilə birlikdə mövcuddur
    private CatchUpService catchUp;    // modul sönülüdürsə null

    @Override
    public void onEnable() {
        saveDefaultConfig();
        FuzzyCommand command = new FuzzyCommand(this);
        var registered = Objects.requireNonNull(getCommand("fuzzy"), "plugin.yml-də /fuzzy yoxdur");
        registered.setExecutor(command);
        registered.setTabCompleter(command);
        startModules();
    }

    @Override
    public void onDisable() {
        stopModules();
    }

    public void reload() {
        stopModules();
        reloadConfig();
        startModules();
    }

    private void startModules() {
        FuzzyConfig config = FuzzyConfig.load(getConfig(), getLogger());
        metrics = new EngineMetrics();
        listen(metrics);

        if (config.inertiaEnabled() || config.dormancyEnabled()) {
            try {
                tickSkip = new TickSkipManager(getServer(), config, metrics, new PaperTickGate());
                calibrator = new Calibrator(tickSkip, metrics, config.autoCalibrateMinutes());
                listen(tickSkip);
                tickSkip.start();
            } catch (ReflectiveOperationException e) {
                getLogger().log(Level.SEVERE, "Bu server versiyasında tick idarəsi dəstəklənmir; "
                        + "inertia və dormancy söndürüldü, catch-up işləyir.", e);
            }
        }
        if (config.catchUpEnabled()) {
            catchUp = new CatchUpService(this, config, metrics);
            listen(new CatchUpListener(catchUp));
            catchUp.start(getServer().getWorlds());
        }
        getServer().getScheduler().runTaskTimer(this, this::tick, 1L, 1L);
    }

    private void tick() {
        if (calibrator != null) calibrator.tick();
        if (tickSkip != null) tickSkip.tick();
        if (catchUp != null) catchUp.tick();
    }

    private void stopModules() {
        getServer().getScheduler().cancelTasks(this);
        HandlerList.unregisterAll(this);
        // Əvvəl entity-lər oyadılır ki, mərmilərin son mövqeyi diskə düzgün yazılsın.
        if (tickSkip != null) tickSkip.stop();
        if (catchUp != null) catchUp.stop(getServer().getWorlds());
        tickSkip = null;
        calibrator = null;
        catchUp = null;
    }

    private void listen(Listener listener) {
        getServer().getPluginManager().registerEvents(listener, this);
    }

    public EngineMetrics metrics() { return metrics; }
    public TickSkipManager tickSkip() { return tickSkip; }
    public Calibrator calibrator() { return calibrator; }
}
