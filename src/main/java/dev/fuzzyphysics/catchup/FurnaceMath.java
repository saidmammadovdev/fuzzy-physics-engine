package dev.fuzzyphysics.catchup;

/** Soba istehsalının qapalı düsturu: dövr yoxdur, keçən vaxtdan asılı olmayaraq O(1). */
public final class FurnaceMath {

    private FurnaceMath() {}

    /**
     * @param burnLeft     cari yanacağın qalan tick-i
     * @param cookProgress cari item-in bişmə tick-i
     * @param cookTotal    bir item üçün lazım olan tick
     * @param inputs       giriş yuvasındakı item sayı (resept yoxdursa 0)
     * @param fuels        yanacaq yuvasındakı item sayı
     * @param fuelTicks    bir yanacağın yanma müddəti (yanacaq naməlumdursa 0)
     * @param outputRoom   çıxışa (soba + sandıq) neçə bişmiş əməliyyat sığır
     */
    public record Input(long burnLeft, long cookProgress, long cookTotal,
                        int inputs, int fuels, long fuelTicks, long outputRoom) {}

    public record Result(int smelted, int fuelUsed, long burnLeft, long cookProgress) {}

    public static Result solve(Input in, long elapsed) {
        long goal = Math.min(in.inputs(), in.outputRoom());
        long workNeeded = goal > 0 ? Math.max(0, goal * in.cookTotal() - in.cookProgress()) : 0;
        long fuelAvailable = in.burnLeft() + in.fuels() * in.fuelTicks();

        // Soba yalnız iş, yanacaq və vaxtın hamısı olduqda işləyir.
        long active = Math.max(0, Math.min(elapsed, Math.min(workNeeded, fuelAvailable)));
        long cooked = in.cookProgress() + active;
        long smelted = goal > 0 ? Math.min(goal, cooked / in.cookTotal()) : 0;

        long fromNewFuel = Math.max(0, active - in.burnLeft());
        long fuelUsed = fromNewFuel == 0 ? 0 : Math.ceilDiv(fromNewFuel, in.fuelTicks());
        long idle = elapsed - active;
        // İş bitəndən sonra yanan yanacaq boşa gedir, vanilla-da olduğu kimi.
        long burnLeft = Math.max(0, in.burnLeft() + fuelUsed * in.fuelTicks() - active - idle);
        // Yanacaqsız qalan yarımçıq item hər tick 2 vahid geri gedir; iş bitibsə tərəqqi sıfırlanır.
        long progress = smelted >= goal ? 0 : Math.max(0, cooked - smelted * in.cookTotal() - 2 * idle);
        return new Result((int) smelted, (int) fuelUsed, burnLeft, progress);
    }
}
