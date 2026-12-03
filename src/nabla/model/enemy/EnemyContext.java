package nabla.model.enemy;

import nabla.model.Entity;
import nabla.model.Player;
import nabla.ui.SoundEvent;
import nabla.util.Position;

/**
 * EnemyContext sebagai pandangan dunia yang dibutuhkan enemy (F05).
 * <p>
 * Enemy tidak memegang {@code Game} secara langsung, cukup lewat interface ini.
 * <ul>
 *   <li><b>Prinsip Dependency Inversion</b> Enemy bergantung pada abstraksi ini,
 *       implementasinya ({@code nabla.game.GameEnemyContext}) ada di layer game.</li>
 *   <li><b>Prinsip Interface Segregation</b> Enemy cuma lihat method yang benar-benar dipakai
 *       (cek tile, posisi player, spawn enemy), bukan seluruh isi Game.</li>
 * </ul>
 * Karena berupa interface, perilaku enemy juga gampang dites tanpa GUI.
 */
public interface EnemyContext {

    /** Tile ada di dalam map. */
    boolean isInside(Position pos);

    /**
     * Tile bisa diinjak {@code mover} sekarang: di dalam map, bukan Gate tertutup,
     * dan tidak ada block/bomb/enemy lain di sana. Player tidak menghalangi.
     */
    boolean isWalkable(Position pos, Entity mover);

    /** Ada block (jenis apa pun) di tile ini, dipakai buat area serangan boss (F05.3.1). */
    boolean isBlockAt(Position pos);

    /** Tile berupa dinding arena: Indestructible Block atau di luar map. */
    boolean isWall(Position pos);

    /** Tile ada di dalam map dan ga dihalangi block atau Gate tertutup (entity diabaikan). */
    boolean isStaticWalkable(Position pos);

    /** Player saat ini, bisa null sebelum game diinisialisasi. */
    Player getPlayer();

    /** Tambahkan enemy baru ke permainan (dipakai Spiderling untuk Hatchling). */
    void spawnEnemy(NormalEnemy enemy);

    /** Jumlah Hatchling yang masih hidup. */
    int countActiveHatchlings();

    /** Kirim event suara ke mixer, aman dipanggil walau listener belum ada. */
    void emit(SoundEvent event);
}
