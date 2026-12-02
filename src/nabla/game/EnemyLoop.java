package nabla.game;

import nabla.model.enemy.BossEnemy;
import nabla.model.enemy.NormalEnemy;
import nabla.singleton.Config;

import java.util.ArrayList;
import java.util.List;

/**
 * EnemyLoop sebagai proses yang memperbarui Normal Enemy dan Boss (F09.3 bagian 3).
 * <p>
 * <ul>
 *   <li><b>Concurrency</b> Jalan di thread sendiri bernama {@code "EnemyLoop"}, paralel dengan
 *       thread GameLoop (player, bomb, map), controller (input), dan renderer.</li>
 * </ul>
 * Tiap tick pegang {@code synchronized (game)} yang sama dengan GameLoop dan renderer
 * (materi Synchronization), jadi list enemy ga pernah diubah dan dibaca bersamaan.
 * Di dalam tick ini cuma lock game yang dipegang, jadi ga ada urutan lock yang bisa bikin deadlock.
 */
public class EnemyLoop implements Runnable {
    private static final double FIXED_DT = Config.TARGET_DT;
    /* batas tick susulan kalau thread sempat tertunda, biar enemy ga "lompat" jauh */
    private static final int MAX_CATCH_UP = 5;

    private final Game game;
    private volatile boolean running = false;
    private Thread thread;

    public EnemyLoop(Game game) {
        this.game = game;
    }

    @Override
    public void run() {
        long last = System.nanoTime();
        double accumulator = 0;
        while (running) {
            long now = System.nanoTime();
            accumulator += (now - last) / 1_000_000_000.0;
            last = now;

            int steps = 0;
            while (accumulator >= FIXED_DT && steps < MAX_CATCH_UP) {
                synchronized (game) {
                    if (game.isPlaying()) tick(FIXED_DT);
                }
                accumulator -= FIXED_DT;
                steps++;
            }
            if (steps == MAX_CATCH_UP) accumulator = 0;

            try {
                Thread.sleep(Config.FAST_SLEEPING_THREAD);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    /**
     * Satu langkah update semua enemy, pemanggil wajib pegang {@code synchronized (game)}.
     * Iterasi pakai salinan list karena Spiderling bisa nambah Hatchling di tengah update.
     */
    public void tick(double dt) {
        if (game.getCurrentMap() == null) return;
        List<NormalEnemy> snapshot = new ArrayList<>(game.getEnemies());
        for (NormalEnemy enemy: snapshot) {
            enemy.update(dt);
        }
        BossEnemy boss = game.getBoss();
        if (boss != null) {
            boss.update(dt);
        }
    }

    public void start() {
        if (running) return;
        running = true;
        thread = new Thread(this, "EnemyLoop");
        thread.setDaemon(true);
        thread.start();
    }

    public void stop() {
        running = false;
        if (thread != null) {
            thread.interrupt();
            try {
                thread.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public boolean isRunning() { return running; }
}
