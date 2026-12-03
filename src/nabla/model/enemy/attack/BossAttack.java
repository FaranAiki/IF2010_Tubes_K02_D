package nabla.model.enemy.attack;

import nabla.model.Player;
import nabla.model.enemy.BossEnemy;
import nabla.model.enemy.EnemyContext;
import nabla.util.Direction;
import nabla.util.Position;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Boss Attack sebagai satu pola serangan boss (F05.3).
 * <p>
 * Tiap serangan adalah subclass sendiri (ScytheSwipe, JumpSlam, Spiderling, WallCrawl), bukan enum + switch.
 * Alurnya dijalankan {@link BossEnemy}: {@link #plan} saat warning dimulai, {@link #onActivate} saat aktif,
 * {@link #onActiveTick} selama aktif, lalu {@link #followUp} saat selesai.
 * <ul>
 *   <li><b>Prinsip Open/Closed</b> serangan baru cukup tambah kelas lalu didaftarkan di
 *       attacksForPhase boss, tanpa ubah BossEnemy.</li>
 *   <li><b>Polymorphism</b> BossEnemy memperlakukan semua serangan lewat tipe {@code BossAttack}.</li>
 * </ul>
 */
public abstract class BossAttack {

    public abstract String getName();

    /** Apakah boss jadi rentan di 4 detik pertama cooldown setelah serangan ini (F05.3.1). */
    public abstract boolean makesBossVulnerable();

    /** Durasi serangan aktif setelah warning, dalam detik. */
    public double getDuration(int phase) {
        return 1.0;
    }

    /** Apakah serangan ini masuk akal dipakai sekarang, sesuai kondisi dan jangkauannya (F05.3.1). */
    public boolean canUse(BossEnemy boss, EnemyContext ctx) {
        return true;
    }

    /** Tentukan arah, target, dan area serangan. Dipanggil sekali saat warning dimulai. */
    public abstract AttackPlan plan(BossEnemy boss, EnemyContext ctx, int phase);

    /** Efek sekali saat serangan aktif (melompat, memanggil Hatchling, ...). */
    public void onActivate(BossEnemy boss, AttackPlan plan, EnemyContext ctx) {
    }

    /** Efek setiap tick selama aktif; {@code progress} 0..1. */
    public void onActiveTick(BossEnemy boss, AttackPlan plan, EnemyContext ctx, double progress) {
    }

    /** Serangan lanjutan tanpa cooldown (Wall Crawl fase 2), null kalau tidak ada. */
    public BossAttack followUp(int phase) {
        return null;
    }

    /** True kalau boss tidak memberi damage kontak selama serangan ini aktif (Wall Crawl). */
    public boolean suppressesContactDamage() {
        return false;
    }

    @Override
    public String toString() {
        return getName();
    }

    /* ===================== helper geometri ===================== */

    /** Posisi player (salinan), atau posisi boss kalau player tidak ada. */
    protected static Position playerPosition(BossEnemy boss, EnemyContext ctx) {
        Player p = ctx.getPlayer();
        Position src = (p != null && p.isActive()) ? p.getPosition() : boss.getPosition();
        return new Position(src.getRow(), src.getCol());
    }

    /** Arah hadap dari {@code from} ke {@code to}, mengikuti sumbu yang jaraknya lebih besar. */
    protected static Direction facing(Position from, Position to, Direction fallback) {
        int dr = to.getRow() - from.getRow();
        int dc = to.getCol() - from.getCol();
        if (dr == 0 && dc == 0) return fallback;
        if (Math.abs(dr) >= Math.abs(dc)) return dr > 0 ? Direction.DOWN : Direction.UP;
        return dc > 0 ? Direction.RIGHT : Direction.LEFT;
    }

    /** Geser {@code p} sejauh {@code n} tile ke arah {@code d} (n boleh negatif). */
    protected static Position offset(Position p, Direction d, int n) {
        return new Position(p.getRow() + d.deltaRow * n, p.getCol() + d.deltaCol * n);
    }

    /**
     * Area persegi (2r+1) × (2r+1) berpusat di {@code center}. Tile di luar map dan tile
     * yang ada block-nya ga dihitung, karena serangan boss ga merusak block (F05.3.1).
     */
    protected static Set<Position> squareArea(Position center, int radius, EnemyContext ctx) {
        Set<Position> tiles = new LinkedHashSet<>();
        for (int dr = -radius; dr <= radius; dr++) {
            for (int dc = -radius; dc <= radius; dc++) {
                addIfOpen(tiles, new Position(center.getRow() + dr, center.getCol() + dc), ctx);
            }
        }
        return tiles;
    }

    protected static void addIfOpen(Set<Position> tiles, Position p, EnemyContext ctx) {
        if (ctx.isInside(p) && !ctx.isBlockAt(p)) {
            tiles.add(p);
        }
    }
}
