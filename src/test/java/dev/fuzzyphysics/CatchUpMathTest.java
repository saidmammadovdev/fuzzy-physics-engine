package dev.fuzzyphysics;

import dev.fuzzyphysics.catchup.BlockIndex;
import dev.fuzzyphysics.catchup.FurnaceMath;
import dev.fuzzyphysics.catchup.FurnaceMath.Input;
import dev.fuzzyphysics.catchup.FurnaceMath.Result;
import dev.fuzzyphysics.catchup.GrowthMath;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class CatchUpMathTest {

    private static final long HOUR = 72_000;

    @Test
    void limitedByInput() {
        assertEquals(new Result(8, 1, 0, 0), FurnaceMath.solve(new Input(0, 0, 200, 8, 5, 1600, 64), HOUR));
    }

    @Test
    void limitedByFuel() {
        assertEquals(new Result(8, 1, 0, 0), FurnaceMath.solve(new Input(0, 0, 200, 64, 1, 1600, 64), HOUR));
    }

    @Test
    void limitedByOutputRoom() {
        assertEquals(new Result(3, 1, 0, 0), FurnaceMath.solve(new Input(0, 0, 200, 64, 10, 1600, 3), HOUR));
        assertEquals(0, FurnaceMath.solve(new Input(0, 0, 200, 64, 10, 1600, 0), HOUR).fuelUsed());
    }

    @Test
    void limitedByTimeKeepsPartialProgress() {
        assertEquals(new Result(2, 1, 1100, 100), FurnaceMath.solve(new Input(0, 0, 200, 64, 10, 1600, 64), 500));
    }

    @Test
    void noRecipeOnlyBurnsDown() {
        assertEquals(new Result(0, 0, 60, 0), FurnaceMath.solve(new Input(100, 0, 1, 0, 0, 0, 0), 40));
    }

    /** Düstur tick-tick işləyən vanilla soba modeli ilə təsadüfi vəziyyətlərdə eyni nəticəni verməlidir. */
    @Test
    void agreesWithTickByTickSimulation() {
        Random random = new Random(42);
        for (int i = 0; i < 20_000; i++) {
            int total = random.nextBoolean() ? 200 : 100;
            Input in = new Input(random.nextInt(4) == 0 ? 0 : random.nextInt(1600), 0, total,
                    random.nextInt(65), random.nextInt(6), new int[]{100, 300, 1600}[random.nextInt(3)], random.nextInt(65));
            if (in.burnLeft() > 0 && in.inputs() > 0) {
                in = new Input(in.burnLeft(), random.nextInt(total), total, in.inputs(), in.fuels(), in.fuelTicks(), in.outputRoom());
            }
            long elapsed = random.nextInt(20_000);
            assertEquals(simulate(in, elapsed), FurnaceMath.solve(in, elapsed), in + " Δt=" + elapsed);
        }
    }

    /** AbstractFurnaceBlockEntity.serverTick-in sadələşdirilmiş modeli. */
    private static Result simulate(Input in, long elapsed) {
        long burn = in.burnLeft(), cook = in.cookProgress();
        int inputs = in.inputs(), fuels = in.fuels(), smelted = 0, used = 0;
        long room = in.outputRoom();
        for (long t = 0; t < elapsed; t++) {
            boolean can = inputs > 0 && room > 0;
            if (burn == 0 && can && fuels > 0) {
                burn = in.fuelTicks();
                fuels--;
                used++;
            }
            if (burn > 0 && can) {
                if (++cook == in.cookTotal()) {
                    cook = 0;
                    inputs--;
                    room--;
                    smelted++;
                }
            } else {
                cook = can ? Math.max(0, cook - 2) : 0;
            }
            if (burn > 0) burn--;
        }
        if (inputs == 0 || room == 0) cook = 0;
        return new Result(smelted, used, burn, cook);
    }

    @Test
    void eggsAndAges() {
        assertEquals(new GrowthMath.Eggs(0, 1000), GrowthMath.eggs(5000, 6000, 16));
        assertEquals(new GrowthMath.Eggs(1, 9000), GrowthMath.eggs(6000, 6000, 16));
        assertEquals(new GrowthMath.Eggs(3, 8000), GrowthMath.eggs(6000 + 19_000, 6000, 16));
        assertEquals(16, GrowthMath.eggs(24 * HOUR, 6000, 16).laid());
        assertEquals(0, GrowthMath.age(-24_000, HOUR));
        assertEquals(-4_000, GrowthMath.age(-24_000, 20_000));
        assertEquals(0, GrowthMath.age(6_000, HOUR));
    }

    @Test
    void cropGrowthIsCappedAndAveragesCorrectly() {
        assertEquals(7, GrowthMath.stages(24 * HOUR, 3, 1.0 / 3, 7, 0));
        assertEquals(0, GrowthMath.stages(HOUR, 0, 1.0 / 3, 7, 0.99));
        assertEquals(1.0 / 3, GrowthMath.cropChance(10), 1e-9);
        Random random = new Random(1);
        double sum = 0;
        for (int i = 0; i < 100_000; i++) sum += GrowthMath.stages(2000, 3, 1.0 / 3, 7, random.nextDouble());
        assertEquals(2000 * 3 / 4096.0 / 3, sum / 100_000, 0.01);
    }

    @Test
    void blockIndexRoundTripIncludingNegativeY() {
        for (int y : new int[]{-64, -1, 0, 319}) {
            int packed = BlockIndex.pack(-17, y, 35);
            assertEquals(15, BlockIndex.x(packed));
            assertEquals(y, BlockIndex.y(packed));
            assertEquals(3, BlockIndex.z(packed));
        }
    }
}
