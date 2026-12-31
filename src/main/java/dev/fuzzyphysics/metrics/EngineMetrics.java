package dev.fuzzyphysics.metrics;

import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Canlı ölçülər. MSPT qənaəti uydurma sabitlə deyil, {@link Calibrator}-un sistemi söndürüb-yandıraraq
 * ölçdüyü "atlanan bir entity tick-inin real dəyəri" ilə hesablanır.
 */
public final class EngineMetrics implements Listener {

    /** Eksponensial orta: təxminən son 100 tick. */
    private static final double SMOOTHING = 0.02;

    private double mspt;
    private double predicted;
    private double dormant;
    private double overheadMs;
    private double lastTickMs;
    /** Atlanan bir entity tick-inin xalis dəyəri (ms); ölçülməyibsə NaN. */
    private double costPerSkip = Double.NaN;

    private CatchUpReport last = CatchUpReport.EMPTY;
    private String lastPlace = "";
    private long lastAtMillis;
    private CatchUpReport total = CatchUpReport.EMPTY;
    private int chunksProcessed;

    @EventHandler
    public void onTickEnd(ServerTickEndEvent event) {
        lastTickMs = event.getTickDuration();
        mspt = smooth(mspt, lastTickMs);
    }

    public void recordTick(int predictedNow, int dormantNow, long nanos) {
        predicted = smooth(predicted, predictedNow);
        dormant = smooth(dormant, dormantNow);
        overheadMs = smooth(overheadMs, nanos / 1.0E6);
    }

    public void recordCatchUp(CatchUpReport report, String place) {
        chunksProcessed++;
        if (report.producedNothing()) return;
        last = report;
        lastPlace = place;
        lastAtMillis = System.currentTimeMillis();
        total = total.plus(report);
    }

    void setCostPerSkip(double millis) {
        costPerSkip = millis;
    }

    public boolean calibrated() {
        return !Double.isNaN(costPerSkip);
    }

    /** Hazırkı təxmini xalis qənaət (ms/tick). */
    public double savedMspt() {
        return calibrated() ? skippedPerTick() * costPerSkip : 0.0;
    }

    public double skippedPerTick() { return predicted + dormant; }
    public double predictedPerTick() { return predicted; }
    public double dormantPerTick() { return dormant; }
    public double mspt() { return mspt; }
    public double overheadMs() { return overheadMs; }
    public double lastTickMs() { return lastTickMs; }
    public CatchUpReport lastCatchUp() { return last; }
    public String lastPlace() { return lastPlace; }
    public long lastAtMillis() { return lastAtMillis; }
    public CatchUpReport totalCatchUp() { return total; }
    public int chunksProcessed() { return chunksProcessed; }

    private static double smooth(double average, double value) {
        return average + (value - average) * SMOOTHING;
    }
}
