package dev.fuzzyphysics.command;

import dev.fuzzyphysics.FuzzyPhysicsPlugin;
import dev.fuzzyphysics.attention.Zone;
import dev.fuzzyphysics.metrics.CatchUpReport;
import dev.fuzzyphysics.metrics.EngineMetrics;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** {@code /fuzzy stats | reload | benchmark [saniyə] | stress <arrows|items|mobs|clear> [say] [məsafə]} */
public final class FuzzyCommand implements TabExecutor {

    private static final String ADMIN = "fuzzy.admin";

    private final FuzzyPhysicsPlugin plugin;

    public FuzzyCommand(FuzzyPhysicsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String action = args.length == 0 ? "stats" : args[0].toLowerCase(Locale.ROOT);
        if (!sender.hasPermission(action.equals("stats") ? "fuzzy.stats" : ADMIN)) {
            say(sender, "<red>İcazəniz yoxdur.");
            return true;
        }
        try {
            switch (action) {
                case "stats" -> stats(sender);
                case "reload" -> {
                    plugin.reload();
                    say(sender, "<green>Konfiqurasiya yeniləndi.");
                }
                case "benchmark" -> benchmark(sender, args.length > 1 ? Integer.parseInt(args[1]) : 10);
                case "stress" -> {
                    return stress(sender, args);
                }
                default -> {
                    return false;
                }
            }
        } catch (NumberFormatException e) {
            say(sender, "<red>Ədəd gözlənilirdi.");
        }
        return true;
    }

    private void stats(CommandSender to) {
        EngineMetrics m = plugin.metrics();
        say(to, "<gold><bold>Fuzzy Physics Engine");
        if (plugin.tickSkip() == null) {
            say(to, "<gray>Tick idarəsi sönülüdür.");
        } else {
            int[] zones = plugin.tickSkip().countZones();
            say(to, "<green>Sharp: " + zones[Zone.SHARP.ordinal()] + "  <yellow>Fuzzy: " + zones[Zone.FUZZY.ordinal()]
                    + "  <gray>Dormant: " + zones[Zone.DORMANT.ordinal()]);
            say(to, "<white>Atlanan entity tick-i (orta): %.1f proqnoz + %.1f yuxuda"
                    .formatted(m.predictedPerTick(), m.dormantPerTick()));
            say(to, "<white>MSPT: %.2f  <gray>(plugin yükü %.3f ms)".formatted(m.mspt(), m.overheadMs()));
            say(to, m.calibrated() ? "<white>Qənaət: ~%.2f ms/tick".formatted(m.savedMspt())
                    : "<gray>Qənaət hələ ölçülməyib: /fuzzy benchmark");
        }
        CatchUpReport total = m.totalCatchUp();
        if (m.lastAtMillis() == 0) {
            say(to, "<aqua>Catch-up: hələ nəticə yoxdur (yoxlanılan qrup: " + m.chunksProcessed() + ")");
        } else {
            long ago = (System.currentTimeMillis() - m.lastAtMillis()) / 1000;
            say(to, "<aqua>Son catch-up: " + m.lastPlace() + ", " + ago + " san əvvəl, Δt = "
                    + m.lastCatchUp().elapsedSeconds() + " san");
            say(to, "<aqua>  " + describe(m.lastCatchUp()));
            say(to, "<aqua>Cəmi: " + describe(total));
        }
    }

    private static String describe(CatchUpReport r) {
        return "bişən " + r.smelted() + ", yanacaq " + r.fuelUsed() + ", bitki mərhələsi " + r.cropStages()
                + ", yumurta " + r.eggs() + ", böyüyən heyvan " + r.animalsAged();
    }

    private void benchmark(CommandSender to, int seconds) {
        if (plugin.calibrator() == null) {
            say(to, "<red>Tick idarəsi sönülüdür.");
            return;
        }
        int phase = Math.clamp(seconds, 2, 60) * 20;
        boolean started = plugin.calibrator().start(phase, r -> say(to,
                "<gold>Benchmark: <green>aktiv %.2f ms <gray>| <red>sönülü %.2f ms <gray>| <white>fərq %.2f ms (tick-də %.0f atlama)"
                        .formatted(r.msptOn(), r.msptOff(), r.saved(), r.skippedPerTick())));
        say(to, started ? "<gray>Ölçülür: " + phase / 20 + " san aktiv, " + phase / 20 + " san sönülü..."
                : "<red>Ölçmə artıq gedir.");
    }

    private boolean stress(CommandSender sender, String[] args) {
        if (args.length < 2) return false;
        if (args[1].equalsIgnoreCase("clear")) {
            say(sender, "<green>Silindi: " + StressScenario.clear(plugin.getServer().getWorlds()));
            return true;
        }
        StressScenario.Kind kind;
        try {
            kind = StressScenario.Kind.valueOf(args[1].toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return false;
        }
        int count = Math.clamp(args.length > 2 ? Integer.parseInt(args[2]) : 500, 1, StressScenario.MAX);
        double distance = Math.clamp(args.length > 3 ? Integer.parseInt(args[3]) : 60, 0, 160);
        Location center = sender instanceof Player player ? player.getLocation()
                : plugin.getServer().getWorlds().getFirst().getSpawnLocation();
        say(sender, "<green>Yaradıldı: " + StressScenario.spawn(center, kind, count, distance));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        Stream<String> options = switch (args.length) {
            case 1 -> sender.hasPermission(ADMIN) ? Stream.of("stats", "reload", "benchmark", "stress") : Stream.of("stats");
            case 2 -> args[0].equalsIgnoreCase("stress") ? Stream.of("arrows", "items", "mobs", "clear") : Stream.empty();
            default -> Stream.empty();
        };
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.filter(o -> o.startsWith(typed)).toList();
    }

    private static void say(CommandSender to, String miniMessage) {
        to.sendMessage(MiniMessage.miniMessage().deserialize(miniMessage));
    }
}
