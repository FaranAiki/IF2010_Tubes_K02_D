package nabla.game;

import nabla.model.bomb.Bomb;
import nabla.model.bomb.BombFactory;
import nabla.model.bomb.Explosion;
import nabla.model.collision.CollisionChecker;
import nabla.model.CharacterLook;
import nabla.model.Entity;
import nabla.model.Player;
import nabla.type.BombType;
import nabla.model.enemy.BossEnemy;
import nabla.model.enemy.EnemyContext;
import nabla.model.enemy.EnemyFactory;
import nabla.model.enemy.NormalEnemy;
import nabla.model.powerup.PowerUp;
import nabla.model.score.ScoreManager;
import nabla.model.world.Map;
import nabla.singleton.Config;
import nabla.type.TileType;
import nabla.type.EnemyBehavior;
import nabla.type.GameState;
import nabla.ui.SoundEvent;
import nabla.util.Direction;
import nabla.util.Position;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.Set;

/**
 * Game state manager utama (F00).
 * <p>
 * Menyediakan satu interface untuk mengakses semua state permainan
 * (player, enemies, bombs, blocks). Hanya urus state dan tidak update loop (GameLoop yg ngurus).
 * <p>
 * Game diakses 4 thread (controller, game loop, enemy loop, renderer), jadi method yang mengubah state
 * dibuat synchronized dan GameLoop.update juga pakai synchronized (game) (materi Synchronization).
 * Renderer yang baca list (getBombs, getExplosions, ...) juga harus di dalam synchronized (game)
 * biar ga kena ConcurrentModificationException.
 */
public class Game {
    private Player player;
    private Map currentMap;
    private BossEnemy boss;

    private final List<NormalEnemy> enemies = new ArrayList<>();
    private final List<Bomb> bombs = new ArrayList<>();
    private final List<Explosion> explosions = new ArrayList<>();
    private final List<PowerUp> powerUps = new ArrayList<>();

    /* aturan skor F08 (enemy, boss, bonus menang) diurus ScoreManager */
    private final ScoreManager scoreManager = new ScoreManager();
    private double timer;
    /* tampilan karakter pilihan pemain, sengaja tidak di-reset saat initialize/restart */
    private final CharacterLook characterLook = new CharacterLook();
    private GameState gameState = GameState.MENU;
    private CollisionChecker collisionChecker;
    private volatile GameEventListener eventListener;

    public Game() {
    }

    public void setEventListener(GameEventListener listener) {
        this.eventListener = listener;
    }

    public GameEventListener getEventListener() {
        return eventListener;
    }

    private void emit(SoundEvent event) {
        GameEventListener l = eventListener;
        if (l != null && event != null) {
            l.onSound(event);
        }
    }

    public synchronized void initialize(Map map) {
        this.currentMap = map;
        this.player = new Player(map.getPlayerSpawn());
        this.bombs.clear();
        this.explosions.clear();
        this.powerUps.clear();
        /* Power-Up yang sudah tergeletak di layout map sejak awal */
        this.powerUps.addAll(map.createInitialPowerUps());
        this.scoreManager.reset();
        this.timer = Config.DEFAULT_TIMER_SECONDS;
        this.collisionChecker = new CollisionChecker(map, this::getAllCollidables);
        spawnEnemies(map);
        this.gameState = GameState.PLAYING;
    }

    /**
     * Normal Enemy di titik spawn masing-masing, Boss di titik spawn boss (F00.2).
     * Dibuat ulang tiap initialize/restart biar posisi, nyawa, dan fase balik ke awal.
     */
    private void spawnEnemies(Map map) {
        EnemyContext context = new GameEnemyContext(this);
        this.enemies.clear();
        List<Position> spawns = map.getEnemySpawns();
        for (int i = 0; i < spawns.size(); i++) {
            this.enemies.add(EnemyFactory.createNormal(spawns.get(i), EnemyFactory.behaviorForIndex(i), context));
        }
        Position bossSpawn = map.getBossSpawn();
        this.boss = bossSpawn != null ? EnemyFactory.createBoss(bossSpawn, context, new Random()) : null;
    }

    private List<Entity> getAllCollidables() {
        List<Entity> all = new ArrayList<>();
        if (player != null) all.add(player);
        all.addAll(enemies);
        if (boss != null) all.add(boss);
        all.addAll(bombs);
        all.addAll(explosions);
        all.addAll(powerUps);
        if (currentMap != null) {
            all.addAll(currentMap.getBlocks());
        }
        return all;
    }

    /**
     * Mulai ulang permainan dengan salinan baru map, jadi block yang sudah hancur
     * kembali dan isi Power-Up block diundi ulang.
     */
    public void restart() {
        if (currentMap != null) {
            initialize(currentMap.freshCopy());
        }
    }

    public CollisionChecker getCollisionChecker() {
        return collisionChecker;
    }

    public Player getPlayer() { return player; }
    public Map getCurrentMap() { return currentMap; }
    public BossEnemy getBoss() { return boss; }
    public void setBoss(BossEnemy boss) { this.boss = boss; }
    public List<NormalEnemy> getEnemies() { return enemies; }
    public List<Bomb> getBombs() { return bombs; }
    public List<Explosion> getExplosions() { return explosions; }
    public List<PowerUp> getPowerUps() { return powerUps; }
    /** @return skor saat ini dari {@link ScoreManager}, aman dibaca dari thread renderer */
    public int getScore() { return scoreManager.getScore(); }
    /** @return pengelola skor F08 milik permainan ini */
    public ScoreManager getScoreManager() { return scoreManager; }
    /**
     * @return tampilan karakter (rompi dan perlengkapan) yang dipilih pemain; objek yang sama
     *         selama aplikasi berjalan, tidak ikut di-reset saat restart. Aman diakses dari thread mana pun.
     */
    public CharacterLook getCharacterLook() { return characterLook; }
    public double getTimer() { return timer; }
    public void setTimer(double t) { this.timer = t; }
    /* synchronized karena dibaca/diubah dari thread controller dan game loop */
    public synchronized GameState getGameState() { return gameState; }
    public synchronized void setGameState(GameState s) { this.gameState = s; }

    public synchronized boolean isPlaying() {
        return gameState == GameState.PLAYING;
    }

    /* ===================== F01 aksi player ===================== */

    /**
     * Gerakin player (F01.2.3). Kalau ketabrak bomb dan player bisa nendang,
     * bomb-nya ditendang (B02).
     * <p>
     * Kalau player ada di ICE, player slide otomatis ke arah yang sama (F07.2).
     *
     * @return true kalau posisi player berubah
     */
    public synchronized boolean movePlayer(Direction dir) {
        if (!isPlaying() || player == null || collisionChecker == null || dir == null) return false;
        
        /* kalau lagi slide di ICE, ga bisa ganti arah - harus nunggu nampak obstacle */
        if (player.isSlidingOnIce()) {
            return false;
        }

        if (player.move(dir, collisionChecker)) {
            /* cek apakah tile baru adalah ICE, kalau ya mulai slide */
            TileType tile = collisionChecker.getTileAt(player.getPosition());
            if (tile == TileType.ICE) {
                player.startIceSlide(dir);
            }
            return true;
        }

        /* gagal gerak, cek ada bomb di depan ga.
         * Kick hanya saat player benar-benar di tile (bukan mid-transition)
         * supaya tidak nendang bomb diagonal gara-gara posisi visual/logis belum sinkron. */
        if (player.canKick() && player.getTargetPosition() == null) {
            Position front = dir.deltaPosition().add(player.getPosition());
            Bomb bomb = getBombAt(front);
            if (bomb != null && !bomb.isMoving() && canBombMoveTo(bomb, dir)) {
                bomb.kick(dir);
                double kickDuration = 1.0 / Config.BOMB_KICK_SPEED * 2.0;
                player.setKick(dir, kickDuration);
                emit(SoundEvent.BOMB_KICK);
            }
        }
        return false;
    }

    public Bomb getBombAt(Position pos) {
        for (Bomb b: bombs) {
            if (b.isActive() && b.getPosition().isSameTile(pos)) return b;
        }
        return null;
    }

    /**
     * Cek bomb bisa geser 1 tile ke arah dir (B02).
     * Penghalang = batas map, block, gate tertutup, bomb lain, enemy, boss, dan player.
     */
    public boolean canBombMoveTo(Bomb bomb, Direction dir) {
        if (collisionChecker == null) return false;
        Position next = dir.deltaPosition().add(bomb.getPosition());
        if (!collisionChecker.isWalkable(next, bomb)) {
            return false;
        }
        /* player blocksMovement() = false jadi dicek manual */
        if (player != null && player.isActive() && player.getPosition().isSameTile(next)) {
            return false;
        }
        return true;
    }

    /**
     * Respawn player ke titik spawn, kalau ketutup cari tile kosong terdekat (F01.2.4).
     */
    public synchronized void respawnPlayer() {
        if (player == null || player.isDead()) return;
        Position spot = findRespawnTile(player.getSpawnPoint());
        player.respawnAt(spot);
    }

    /* BFS dari spawn, ambil tile pertama yang bisa diinjak */
    private Position findRespawnTile(Position spawn) {
        if (collisionChecker == null) return spawn;
        Queue<Position> queue = new LinkedList<>();
        Set<String> visited = new HashSet<>();
        queue.add(spawn);
        visited.add(spawn.getRow() + "," + spawn.getCol());

        while (!queue.isEmpty()) {
            Position cur = queue.poll();
            if (isFreeForRespawn(cur)) {
                return cur;
            }
            for (Direction d: Direction.values()) {
                Position nxt = d.deltaPosition().add(cur);
                String key = nxt.getRow() + "," + nxt.getCol();
                if (!collisionChecker.isInside(nxt) || visited.contains(key)) continue;
                /* jangan nembus block/tembok waktu nyari */
                if (currentMap.getBlockAt(nxt) != null) continue;
                visited.add(key);
                queue.add(nxt);
            }
        }
        /* harusnya ga sampai sini, balik ke spawn aja */
        return spawn;
    }

    private boolean isFreeForRespawn(Position pos) {
        /* api ledakan ga dihitung, player kebal 1.5 detik > durasi ledakan 0.5 detik */
        return collisionChecker.isWalkable(pos, player);
    }

    /* ===================== F02 aksi bomb ===================== */

    public synchronized boolean placeBomb() {
        if (!isPlaying() || player == null || currentMap == null) return false;
        if (player.getTargetPosition() != null || player.getQueuedDirection() != null) {
            /* tunggu sampai player commit ke tile */
            return player.queueBomb();
        }
        return placeBombAtPlayer();
    }

    /* dipanggil GameLoop saat ada queued bomb dan player sudah commit */
    public synchronized boolean consumeQueuedBomb() {
        if (!isPlaying() || player == null || !player.isBombQueued()) return false;
        if (player.getTargetPosition() != null || player.getQueuedDirection() != null) return false;
        player.clearQueuedBomb();
        return placeBombAtPlayer();
    }

    private boolean placeBombAtPlayer() {
        if (player == null || currentMap == null) return false;
        Position pos = player.getPosition();
        /* tile harus bisa dilalui dan ga ada bomb aktif lain (F02.3) */
        if (getBombAt(pos) != null) return false;
        if (currentMap.getBlockAt(pos) != null) return false;
        if (collisionChecker != null && collisionChecker.getTileAt(pos) == nabla.type.TileType.GATE_CLOSED) return false;
        BombType type = player.getSelectedBombType();
        if (type == BombType.REMOTE && !player.isRemoteUnlocked()) return false;

        if (!player.placeBomb()) return false;
        Bomb bomb = BombFactory.create(type, player, new Position(pos.getRow(), pos.getCol()), player.getBlastRange());
        bombs.add(bomb);
        emit(SoundEvent.BOMB_PLACE);
        return true;
    }

    /* F02.3.2 pilih bomb, return false kalau ga boleh (remote belum unlock) */
    public synchronized boolean selectBombType(BombType type) {
        if (player == null) return false;
        return player.selectBombType(type);
    }

    public synchronized BombType cycleBombType() {
        if (player == null) return BombType.NORMAL;
        BombType next = player.cycleBombType();
        emit(SoundEvent.MENU_SELECT);
        return next;
    }

    /**
     * F02.3.3 ledakin semua remote bomb punya player.
     * Kondisi gagal (ga ada remote bomb aktif) dicek pakai {@link #hasActiveRemoteBomb()}.
     */
    public synchronized void detonateRemoteBombs() {
        if (player == null) return;
        boolean any = false;
        for (Bomb b: bombs) {
            if (b.isActive() && b.getOwner() == player && b.getType() == BombType.REMOTE) {
                b.trigger();
                any = true;
            }
        }
        if (any) emit(SoundEvent.REMOTE_DETONATE);
    }

    public synchronized boolean hasActiveRemoteBomb() {
        if (player == null) return false;
        for (Bomb b: bombs) {
            if (b.isActive() && b.getOwner() == player && b.getType() == BombType.REMOTE) {
                return true;
            }
        }
        return false;
    }
}
