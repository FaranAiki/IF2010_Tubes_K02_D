package nabla.model.score;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Pengelola skor permainan (F08).
 * <p>
 * Aturan skor:
 * <ul>
 *   <li>Skor dimulai dari 0 dan kembali ke 0 lewat {@link #reset()}.</li>
 *   <li>Normal Enemy dikalahkan: +{@value #NORMAL_ENEMY_POINTS}.</li>
 *   <li>Boss dikalahkan: +{@value #BOSS_POINTS}, hanya sekali per permainan.</li>
 *   <li>Bonus menang: +{@value #POINTS_PER_LIFE} per nyawa tersisa dan
 *       +{@value #POINTS_PER_SECOND} per detik penuh sisa timer (dibulatkan ke bawah),
 *       hanya sekali per permainan. Saat LOSE bonus ini tidak dipanggil.</li>
 * </ul>
 * <p>
 * <b>Concurrency:</b> skor dibaca thread renderer dan diubah thread GameLoop.
 * Nilai skor disimpan di {@link AtomicInteger} sehingga renderer bisa membaca
 * tanpa lock (tidak perlu masuk {@code synchronized (game)} hanya untuk HUD) dan
 * penambahan tidak pernah hilang. Penanda "sudah diberikan" untuk bonus boss dan
 * bonus menang memakai {@link AtomicBoolean#compareAndSet(boolean, boolean)}, jadi
 * walaupun dipanggil berulang (atau dari dua thread sekaligus) poinnya tetap
 * hanya masuk sekali.
 */
public class ScoreManager {
    /** Poin untuk setiap Normal Enemy yang dikalahkan. */
    public static final int NORMAL_ENEMY_POINTS = 100;
    /** Poin untuk mengalahkan boss (sekali per permainan). */
    public static final int BOSS_POINTS = 500;
    /** Bonus menang untuk setiap nyawa tersisa. */
    public static final int POINTS_PER_LIFE = 100;
    /** Bonus menang untuk setiap detik penuh sisa timer. */
    public static final int POINTS_PER_SECOND = 10;

    private final AtomicInteger score = new AtomicInteger(0);
    private final AtomicBoolean bossAwarded = new AtomicBoolean(false);
    private final AtomicBoolean winBonusApplied = new AtomicBoolean(false);

    /**
     * Mengembalikan skor ke 0 dan membuka lagi bonus boss serta bonus menang.
     * Dipanggil saat permainan diinisialisasi atau di-restart.
     */
    public void reset() {
        bossAwarded.set(false);
        winBonusApplied.set(false);
        score.set(0);
    }

    /**
     * Menambah {@value #NORMAL_ENEMY_POINTS} poin karena satu Normal Enemy dikalahkan.
     */
    public void onNormalEnemyDefeated() {
        score.addAndGet(NORMAL_ENEMY_POINTS);
    }

    /**
     * Menambah {@value #BOSS_POINTS} poin karena boss dikalahkan.
     * Pemanggilan berikutnya diabaikan sampai {@link #reset()}.
     *
     * @return true kalau poin boss baru saja diberikan, false kalau sudah pernah
     */
    public boolean onBossDefeated() {
        if (!bossAwarded.compareAndSet(false, true)) {
            return false;
        }
        score.addAndGet(BOSS_POINTS);
        return true;
    }

    /**
     * Menambah bonus kemenangan: {@value #POINTS_PER_LIFE} per nyawa tersisa dan
     * {@value #POINTS_PER_SECOND} per detik penuh sisa timer (dibulatkan ke bawah).
     * Hanya berlaku sekali sampai {@link #reset()}. Nilai negatif dianggap 0.
     * Jangan dipanggil saat LOSE.
     *
     * @param livesLeft nyawa player yang tersisa
     * @param timerLeft sisa timer dalam detik
     * @return besar bonus yang ditambahkan, 0 kalau bonus sudah pernah diberikan
     */
    public int applyWinBonus(int livesLeft, double timerLeft) {
        if (!winBonusApplied.compareAndSet(false, true)) {
            return 0;
        }
        int lives = Math.max(0, livesLeft);
        int seconds = (int) Math.floor(Math.max(0.0, timerLeft));
        int bonus = lives * POINTS_PER_LIFE + seconds * POINTS_PER_SECOND;
        score.addAndGet(bonus);
        return bonus;
    }

    /** @return skor saat ini, aman dibaca dari thread mana pun */
    public int getScore() {
        return score.get();
    }

    /** @return true kalau poin boss sudah diberikan */
    public boolean isBossAwarded() {
        return bossAwarded.get();
    }

    /** @return true kalau bonus menang sudah diberikan */
    public boolean isWinBonusApplied() {
        return winBonusApplied.get();
    }
}
