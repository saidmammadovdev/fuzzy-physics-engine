package dev.fuzzyphysics.metrics;

import dev.fuzzyphysics.inertia.TickSkipManager;

import java.util.Arrays;
import java.util.function.Consumer;

/**
 * A/B ölçmə: N tick sistem aktiv, N tick sönülü. Median götürülür ki, GC və chunk yükləmə
 * sıçrayışları nəticəni pozmasın. Hər fazanın ilk tick-ləri (keçid effekti) atılır.
 */
public final class Calibrator {

    private static final int WARMUP = 20;
    private static final int AUTO_PHASE = 40;
    /** Bundan az atlanan tick olanda fərq ölçmə səs-küyündən kiçikdir. */
    private static final double MIN_SKIPS = 20.0;

    public record Result(double msptOn, double msptOff, double skippedPerTick) {
        public double saved() { return msptOff - msptOn; }
    }

    private final TickSkipManager manager;
    private final EngineMetrics metrics;
    private final long autoIntervalTicks;

    private long idleTicks;
    private double[] on;
    private double[] off;
    private double skipped;
    private int elapsed = -1; // -1 = ölçmə getmir
    private Consumer<Result> callback;

    public Calibrator(TickSkipManager manager, EngineMetrics metrics, int autoMinutes) {
        this.manager = manager;
        this.metrics = metrics;
        this.autoIntervalTicks = autoMinutes * 1_200L;
        // İlk avtomatik ölçmə serverin isinməsindən sonra, bir dəqiqəyə.
        this.idleTicks = Math.max(0, autoIntervalTicks - 1_200L);
    }

    /** @return artıq ölçmə gedirsə {@code false} */
    public boolean start(int phaseTicks, Consumer<Result> whenDone) {
        if (elapsed >= 0) return false;
        on = new double[phaseTicks];
        off = new double[phaseTicks];
        elapsed = 0;
        callback = whenDone;
        return true;
    }

    /** Hər tick-in əvvəlində çağırılır; {@code lastTickMs} əvvəlki tick-ə aiddir. */
    public void tick() {
        if (elapsed < 0) {
            if (autoIntervalTicks > 0 && ++idleTicks >= autoIntervalTicks) {
                idleTicks = 0;
                if (metrics.skippedPerTick() >= MIN_SKIPS) start(AUTO_PHASE, r -> {});
            }
            return;
        }
        int phase = WARMUP + on.length;
        if (elapsed > 0) {
            int measured = elapsed - 1;
            int index = measured % phase - WARMUP;
            if (index >= 0) (measured < phase ? on : off)[index] = metrics.lastTickMs();
        }
        if (elapsed == phase) {
            skipped = metrics.skippedPerTick();
            manager.setPaused(true);
        }
        if (elapsed == 2 * phase) {
            finish();
        } else {
            elapsed++;
        }
    }

    private void finish() {
        elapsed = -1;
        idleTicks = 0;
        manager.setPaused(false);
        Result result = new Result(median(on), median(off), skipped);
        if (skipped >= MIN_SKIPS) metrics.setCostPerSkip(Math.max(0.0, result.saved() / skipped));
        callback.accept(result);
    }

    private static double median(double[] values) {
        double[] sorted = values.clone();
        Arrays.sort(sorted);
        return sorted[sorted.length / 2];
    }
}
