package nabla.game;


import nabla.model.bomb.Bomb;
import nabla.model.bomb.Explosion;
import nabla.model.block.Block;
import nabla.model.Player;
import nabla.model.enemy.BossEnemy;
import nabla.model.enemy.NormalEnemy;
import nabla.model.powerup.PowerUp;
import nabla.singleton.Config;
import nabla.type.BombType;
import nabla.type.GameState;
import nabla.type.TileType;
import nabla.ui.SoundEvent;
import nabla.util.Direction;
import nabla.util.Position;
import nabla.model.collision.CollisionChecker;
import nabla.model.world.Map;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Game Loop sebagai proses utama yang berjalan selama permainan berlangsung (F09.3).
 * <p>
 * <ul>
 *   <li><b>Design Pattern Concurrency</b>
 *       Berjalan di thread terpisah dan update state secara
 *       periodik (fixed timestep). Thread ini adalah "game thread".
 *  </li>
 *   <li><b>Design Pattern Single Responsibility</b>
 *       Hanya urus update state, bukan input
 *       atau rendering dan juga bukan Game itu sendiri.
 *   </li>
 * </ul>
 */
public class GameLoop implements Runnable {
    private final Game game;
    /* thread paralel untuk Normal Enemy dan Boss (F09.3, F05) */
    private final EnemyLoop enemyLoop;
    private volatile boolean running = false;
    private Thread thread;
    private double accumulator = 0.0;
    private static final double FIXED_DT = Config.TARGET_DT;

    /* batas rantai ledakan per tick biar ga macet (F03.2) */
    private static final int MAX_CHAIN_PER_TICK = 50;

    public GameLoop(Game game) {
        this.game = game;
        this.enemyLoop = new EnemyLoop(game);
    }

    @Override
    public void run() {
        long lastTime = System.nanoTime();
        while (running) {
            long now = System.nanoTime();
            double dt = (now - lastTime) / 1_000_000_000.0;
            lastTime = now;

            accumulator += dt;

            while (accumulator >= FIXED_DT) {
                /* fiks kalau game lemot biar tetep sesuai sama ekspektasi */
                if (game.isPlaying()) {
                    update(FIXED_DT);
                }
                accumulator -= FIXED_DT;
            }

            try {
                Thread.sleep(Config.FAST_SLEEPING_THREAD);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    /* package-private biar bisa dipanggil langsung buat testing */
    void update(double dt) {
        synchronized (game) {
            updateInternal(dt);
        }
    }

    private void updateInternal(double dt) {
        if (game.getCurrentMap() == null) return;

        game.setTimer(Math.max(0, game.getTimer() - dt));
        if (game.getTimer() <= 0) {
            game.setGameState(GameState.LOSE);
            return;
        }

        CollisionChecker checker = game.getCollisionChecker();
        Player player = game.getPlayer();
        if (player != null) {
            player.update(dt);
            /* lanjutkan belokan buffered setelah commit agar belok tetap mulus */
            player.continueQueuedMove(checker);
            /* bomb yang ditunda saat in-between, taruh setelah commit */
            if (player.isBombQueued() && player.getTargetPosition() == null && player.getQueuedDirection() == null) {
                game.consumeQueuedBomb();
                player.continueQueuedMove(checker);
            }
            /* F07.2: auto-slide di ICE */
            if (player.isSlidingOnIce()) {
                Direction slideDir = player.getSlideDirection();
                if (slideDir != null && checker != null) {
                    /* saat sliding, gunakan targetPosition kalau ada, atau position */
                    Position current = player.getTargetPosition() != null ? player.getTargetPosition() : player.getPosition();
                    Position next = slideDir.deltaPosition().add(current);
                    TileType nextTile = checker.getTileAt(next);
                    boolean canSlide = checker.canMove(current, slideDir, player);
                    if (canSlide && nextTile == TileType.ICE) {
                        player.move(slideDir, checker);
                    } else {
                        /* nampak obstacle atau tile bukan ICE -> berhenti slide */
                        player.stopIceSlide();
                    }
                }
            }
        }
        /* gerak Normal Enemy dan serangan Boss diurus thread EnemyLoop (F09.3) */

        /* B02 gerakin bomb yg ditendang dulu baru fuse */
        updateKickedBombs(dt);

        for (Bomb bomb: game.getBombs()) {
            bomb.update(dt);
        }
        processDetonations();

        for (Explosion explosion: game.getExplosions()) {
            explosion.update(dt);
        }
        /* cek ulang tiap tick karena entity bisa jalan masuk ke api selama 0.5 detik */
        for (Explosion explosion: game.getExplosions()) {
            if (explosion.isActive()) {
                applyExplosion(explosion);
            }
        }
        /* hapus yang udah ga aktif pakai Iterator (materi Collections) */
        Iterator<Explosion> itEx = game.getExplosions().iterator();
        while (itEx.hasNext()) {
            if (!itEx.next().isActive()) itEx.remove();
        }
        Iterator<NormalEnemy> itEnemy = game.getEnemies().iterator();
        while (itEnemy.hasNext()) {
            if (!itEnemy.next().isActive()) itEnemy.remove();
        }

        if (checker != null && player != null && player.isActive()) {
            checker.resolveCollisions(player, player.getPosition());
        }
        if (player != null && player.isNeedRespawn()) {
            game.respawnPlayer();
        }
        Iterator<PowerUp> itPu = game.getPowerUps().iterator();
        while (itPu.hasNext()) {
            if (!itPu.next().isActive()) itPu.remove();
        }
        checkGameEnd();
    }

    /**
     * Bomb yang udah meledak -> bikin explosion, balikin kapasitas.
     * Ledakan bisa memicu bomb lain (chain), diulang sampai ga ada lagi
     * tapi dibatasi MAX_CHAIN_PER_TICK.
     */
    private void processDetonations() {
        int count = 0;
        boolean adaYangMeledak = true;
        while (adaYangMeledak && count < MAX_CHAIN_PER_TICK) {
            adaYangMeledak = false;
            List<Bomb> detonated = new ArrayList<>();
            for (Bomb bomb: game.getBombs()) {
                if (bomb.isActive() && bomb.isTriggered()) {
                    /* langsung ledakin tanpa nunggu tick berikutnya */
                    bomb.update(0);
                }
                if (!bomb.isActive()) {
                    detonated.add(bomb);
                }
            }
            game.getBombs().removeAll(detonated);

            for (Bomb bomb: detonated) {
                if (!bomb.hasExploded()) continue; /* jaga2 aja */
                spawnExplosion(bomb);
                if (bomb.getOwner() != null) {
                    bomb.getOwner().releaseBombCapacity();
                }
                adaYangMeledak = true;
                count++;
            }
        }
    }

    private void spawnExplosion(Bomb bomb) {
        Explosion explosion = bomb.createExplosion();
        explosion.setTiles(collectExplosionTiles(explosion.getPosition(), explosion.getBlastRange()));
        /* block yang kena di ujung ledakan dihancurin sekali aja */
        boolean broke = false;
        for (Block block: collectHitBlocks(explosion.getPosition(), explosion.getBlastRange())) {
            if (block.isDestructibleByBombType(explosion.getBombType())) {
                destroyBlock(block);
                broke = true;
            }
        }
        explosion.setApplied(true);
        game.getExplosions().add(explosion);
        emit(bomb.getType() == BombType.PUMPED ? SoundEvent.EXPLOSION_PUMPED : SoundEvent.EXPLOSION_NORMAL);
        if (broke) emit(SoundEvent.BLOCK_BREAK);
        /* langsung kena di tick yg sama */
        applyExplosion(explosion);
    }

    /**
     * Kena-in semua yang ada di area ledakan (F03.2).
     * Tiap entity cuma kena 1x per explosion.
     */
    private void applyExplosion(Explosion explosion) {
        List<Position> affected = explosion.getTiles();
        int damage = explosion.getDamage();

        Player player = game.getPlayer();
        if (player != null && player.isActive() && !explosion.wasHit(player)
                && explosion.covers(player.getPosition())) {
            /* kalau lagi invulnerable ga dihitung kena */
            if (!player.isInvulnerable()) {
                explosion.markHit(player);
                if (player.applyExplosion(damage, affected)) {
                    emit(SoundEvent.PLAYER_HIT);
                }
            }
        }

        for (NormalEnemy enemy: game.getEnemies()) {
            if (!enemy.isActive() || explosion.wasHit(enemy)) continue;
            if (explosion.covers(enemy.getPosition())) {
                explosion.markHit(enemy);
                enemy.applyExplosion(damage, affected);
                emit(SoundEvent.ENEMY_HIT);
                if (!enemy.isActive()) {
                    game.getScoreManager().onNormalEnemyDefeated();
                }
            }
        }

        BossEnemy boss = game.getBoss();
        if (boss != null && boss.isActive() && !explosion.wasHit(boss)
                && explosion.covers(boss.getPosition())) {
            /* boss cuma kena kalau rentan, kalau ga rentan biarin dulu siapa tau nanti rentan */
            if (boss.isVulnerable()) {
                explosion.markHit(boss);
                boss.applyExplosion(damage, affected);
                emit(SoundEvent.ENEMY_HIT);
                if (!boss.isActive()) {
                    /* F08: skor boss saat dikalahkan */
                    game.getScoreManager().onBossDefeated();
                }
            }
        }

        /* bomb lain yg kena langsung terpicu */
        for (Bomb bomb: game.getBombs()) {
            if (bomb.isActive() && explosion.covers(bomb.getPosition())) {
                bomb.trigger();
            }
        }
    }

    /**
     * Hitung tile yang kena ledakan (F03.2).
     * Tile block (dan bekas block yg hancur) bukan bagian area ledakan.
     */
    private List<Position> collectExplosionTiles(Position center, int range) {
        List<Position> tiles = new ArrayList<>();
        tiles.add(center);
        Map map = game.getCurrentMap();

        for (Direction dir : Direction.values()) {
            for (int i = 1; i <= range; i++) {
                Position target = new Position(center.getRow() + dir.deltaRow * i, center.getCol() + dir.deltaCol * i);
                if (stopsExplosionAt(target)) {
                    break;
                }
                /* semua jenis block nahan ledakan */
                if (map.getBlockAt(target) != null) {
                    break;
                }
                tiles.add(target);
            }
        }
        return tiles;
    }

    /**
     * Cari block pertama yang ketabrak ledakan di tiap arah.
     * Yang hancur atau ngga ditentuin di spawnExplosion sesuai jenis bomb.
     */
    private List<Block> collectHitBlocks(Position center, int range) {
        List<Block> hit = new ArrayList<>();
        Map map = game.getCurrentMap();

        for (Direction dir : Direction.values()) {
            for (int i = 1; i <= range; i++) {
                Position target = new Position(center.getRow() + dir.deltaRow * i, center.getCol() + dir.deltaCol * i);
                if (stopsExplosionAt(target)) {
                    break;
                }
                Block block = map.getBlockAt(target);
                if (block != null) {
                    hit.add(block);
                    break;
                }
            }
        }
        return hit;
    }

    /* luar map atau gate tertutup (gate kebuka/water/ice lewat aja) */
    private boolean stopsExplosionAt(Position target) {
        Map map = game.getCurrentMap();
        if (target.getRow() < 0 || target.getRow() >= map.getHeight()
                || target.getCol() < 0 || target.getCol() >= map.getWidth()) {
            return true;
        }
        CollisionChecker checker = game.getCollisionChecker();
        return checker != null && checker.getTileAt(target) == TileType.GATE_CLOSED;
    }

    private void destroyBlock(Block block) {
        Map map = game.getCurrentMap();
        PowerUp hidden = block.getContainedPowerUp();
        block.destroy();
        map.removeBlock(block);
        if (hidden != null) {
            /* powerup muncul setelah block hancur, ga ikut kena ledakan ini */
            game.getPowerUps().add(hidden);
        }
    }

    /**
     * B02 bomb yg ditendang jalan terus sampai nabrak sesuatu.
     */
    private void updateKickedBombs(double dt) {
        for (Bomb bomb: game.getBombs()) {
            if (!bomb.isActive() || !bomb.isMoving()) continue;
            if (!bomb.advanceKick(dt)) continue;

            Direction dir = bomb.getKickDirection();
            if (game.canBombMoveTo(bomb, dir)) {
                bomb.moveTo(dir.deltaPosition().add(bomb.getPosition()));
                /* kalau udah ga bisa jalan lagi, berhenti */
                if (!game.canBombMoveTo(bomb, dir)) {
                    bomb.stopMoving();
                }
            } else {
                bomb.stopMoving();
            }
        }
    }

    private void emit(SoundEvent event) {
        try {
            GameEventListener l = game.getEventListener();
            if (l != null && event != null) l.onSound(event);
        } catch (Exception ignored) {
        }
    }

    private void checkGameEnd() {
        Player player = game.getPlayer();
        if (player == null) return;

        if (player.isDead()) {
            if (game.getGameState() != GameState.LOSE) emit(SoundEvent.GAME_OVER);
            game.setGameState(GameState.LOSE);
            return;
        }

        boolean allEnemiesDead = game.getEnemies().isEmpty()
                && (game.getBoss() == null || !game.getBoss().isActive());
        Position exit = game.getCurrentMap().getExit();
        if (allEnemiesDead && exit != null && player.getPosition().isSameTile(exit)) {
            if (game.getGameState() != GameState.WIN) {
                /* F08: bonus menang hanya saat transisi ke WIN */
                game.getScoreManager().applyWinBonus(player.getLives(), game.getTimer());
                emit(SoundEvent.WIN);
            }
            game.setGameState(GameState.WIN);
        }
    }

    public void start() {
        if (running) return;
        running = true;
        thread = new Thread(this, "GameLoop");
        // TODO tambahin Thread input line dan Renderer
        thread.start();
        enemyLoop.start();
    }

    public void stop() {
        running = false;
        enemyLoop.stop();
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
    public double getDelta() { return FIXED_DT; }
}
