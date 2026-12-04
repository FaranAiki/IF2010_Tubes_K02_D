package nabla.model;

import nabla.model.component.BombInventory;
import nabla.model.component.HealthStats;
import nabla.model.collision.CollisionChecker;
import nabla.model.enemy.Enemy;
import nabla.type.BombType;
import nabla.util.Direction;
import nabla.util.Position;
import nabla.model.bomb.ICanUseBomb;
import nabla.singleton.Config;

import java.util.List;

/**
 * Player (Deeper) entitas yang dikendalikan pemain (F01).
 * <p>
 * Menggunakan Composition: memiliki HealthStats dan BombInventory.
 * Respawn (cari tile kosong) diurus Game karena butuh tau isi map,
 * Player cuma kasih tanda {@link #isNeedRespawn()}.
 */
public class Player extends Entity implements ICanUseBomb {
    private Direction direction = Direction.DOWN;
    private int blastRange = Config.DEFAULT_BLAST_RANGE;
    private double speed = Config.DEFAULT_SPEED;
    private boolean invulnerable = false;
    private double invulnerableTime = 0;
    private boolean remoteUnlocked = false;
    private boolean canKick = Config.BOMB_KICK_ENABLED;

    /* jeda antar langkah biar geraknya ikut speed (F01.2.1) */
    private double moveCooldown = 0;
    private Position targetPosition = null; /* tile tujuan saat sedang bergerak */
    private Direction queuedDirection = null; /* input belok yang dibuffer saat mid-move */
    private boolean queuedBomb = false; /* bomb yang ditunda sampai commit tile */

    /* ice sliding (F07.2) */
    private boolean isSlidingOnIce = false;
    private Direction slideDirection = null;

    /* kick animation (B02) */
    private double kickTime = 0;
    private Direction kickDirection = null;

    /* titik spawn disimpan buat respawn (F01.2.4) */
    private final Position spawnPoint;
    private boolean needRespawn = false;

    private final HealthStats health;
    private final BombInventory bombInventory;

    public Player(Position position) {
        super(new Position(position.getRow(), position.getCol()));
        this.spawnPoint = new Position(position.getRow(), position.getCol());
        this.health = new HealthStats(Config.DEFAULT_LIVES, Config.MAX_LIVES);
        this.bombInventory = new BombInventory(Config.DEFAULT_BOMB_CAPACITY, BombType.NORMAL);
    }

    /**
     * Gerak player ke arah tertentu.
     * <p>
     * Alur: Controller -> Game -> Player -> CollisionChecker -> balik ke Player.
     * Player nanya checker apakah bisa bergerak, jika bisa update posisi.
     * <p>
     * Saat sedang bergerak (cooldown > 0), arah sama diteruskan, arah lawan
     * membalik animasi, dan arah tegak lurus boleh "corner" dengan commit
     * early ke tile target saat sudah cukup dekat - ini menghindari stutter
     * tanpa teleport visual (GameView meretarget tween dari posisi interpolasi).
     */
    public boolean move(Direction dir, CollisionChecker checker) {
        if (dir == null || checker == null || !isActive()) return false;

        /* sedang bergerak antar tile */
        if (moveCooldown > 0 && targetPosition != null) {
            Direction currentMoveDir = getMoveDirection();
            if (currentMoveDir != null) {
                if (dir == currentMoveDir) {
                    queuedDirection = null;
                    return false;
                }
                if (dir == currentMoveDir.opposite()) {
                    /* balik arah: animasi mundur ke tile asal */
                    this.direction = dir;
                    targetPosition = new Position(position.getRow(), position.getCol());
                    moveCooldown = getStepTime();
                    queuedDirection = null;
                    return false;
                }
                /* tegak lurus: buffer belokan, eksekusi saat commit biar ga teleport */
                queuedDirection = dir;
                return false;
            }
            queuedDirection = dir;
            return false;
        }

        boolean committed = false;
        /* cooldown selesai, commit ke targetPosition kalau ada */
        if (targetPosition != null) {
            position = new Position(targetPosition.getRow(), targetPosition.getCol());
            targetPosition = null;
            checker.resolveCollisions(this, position);
            committed = true;
        }

        /* kalau ada belokan yang dibuffer, coba belok dulu dari tile yang baru dicommit */
        Direction desired = queuedDirection != null ? queuedDirection : dir;
        queuedDirection = null;
        this.direction = desired;
        if (checker.canMove(position, desired, this)) {
            targetPosition = desired.deltaPosition().add(position);
            moveCooldown = getStepTime();
            return committed;
        }
        /* kalau belokan buffered gagal, coba arah input asli */
        if (desired != dir) {
            this.direction = dir;
            if (checker.canMove(position, dir, this)) {
                targetPosition = dir.deltaPosition().add(position);
                moveCooldown = getStepTime();
                return committed;
            }
        }
        return committed;
    }

    private Direction getMoveDirection() {
        if (targetPosition == null) return null;
        int dr = targetPosition.getRow() - position.getRow();
        int dc = targetPosition.getCol() - position.getCol();
        for (Direction d : Direction.values()) {
            if (d.deltaRow == dr && d.deltaCol == dc) return d;
        }
        return null;
    }

    /* waktu yang dibutuhkan buat 1 langkah, makin cepat makin kecil */
    public double getStepTime() {
        return 1.0 / (Config.BASE_TILES_PER_SECOND * speed);
    }

    /* progress 0..1 menuju targetPosition; 1 kalau tidak sedang bergerak */
    public double getMoveProgress() {
        if (targetPosition == null) return 1.0;
        double step = getStepTime();
        if (step <= 0) return 1.0;
        return Math.max(0.0, Math.min(1.0, 1.0 - (moveCooldown / step)));
    }

    /* posisi interpolasi logis, dipakai buat cek kick/collision yang sensitif arah */
    public Position getInterpolatedPosition() {
        if (targetPosition == null) return position;
        double p = getMoveProgress();
        double row = position.getRow() + (targetPosition.getRow() - position.getRow()) * p;
        double col = position.getCol() + (targetPosition.getCol() - position.getCol()) * p;
        return new Position((int) Math.round(row), (int) Math.round(col));
    }

    public boolean canMoveNow() {
        return moveCooldown <= 0;
    }

    public boolean placeBomb() {
        return bombInventory.tryPlace();
    }

    public void releaseBombCapacity() {
        bombInventory.release();
    }

    /**
     * Pilih jenis bomb untuk pemasangan berikutnya (F02.3).
     * Remote cuma bisa kalau udah punya Remote Detonator.
     */
    public boolean selectBombType(BombType type) {
        if (type == null) return false;
        if (type == BombType.REMOTE && !remoteUnlocked) {
            return false;
        }
        bombInventory.setSelectedType(type);
        return true;
    }

    /* ganti2 NORMAL -> PUMPED -> REMOTE (kalau ada) -> NORMAL */
    public BombType cycleBombType() {
        BombType now = getSelectedBombType();
        BombType next;
        if (now == BombType.NORMAL) {
            next = BombType.PUMPED;
        } else if (now == BombType.PUMPED && remoteUnlocked) {
            next = BombType.REMOTE;
        } else {
            next = BombType.NORMAL;
        }
        bombInventory.setSelectedType(next);
        return next;
    }

    /**
     * Kurangi 1 nyawa (F01.2.2).
     *
     * @return true kalau damage beneran masuk (tidak sedang invulnerable)
     */
    public boolean takeDamage() {
        if (invulnerable || isDead()) return false;
        health.takeDamage(1);
        if (!isDead()) {
            /* masih hidup -> nanti dipindah ke spawn sama Game */
            needRespawn = true;
            /* sementara kebal dulu biar ga kena 2x di tick yg sama */
            invulnerable = true;
            invulnerableTime = Config.RESPAWN_INVULNERABLE_TIME;
        }
        return true;
    }

    /**
     * Dipanggil Game setelah nemu tile buat respawn.
     */
    public boolean queueBomb() {
        if (!isActive() || isDead()) return false;
        if (targetPosition == null && queuedDirection == null) return false;
        queuedBomb = true;
        return true;
    }

    public boolean isBombQueued() { return queuedBomb; }
    public void clearQueuedBomb() { queuedBomb = false; }

    public void respawnAt(Position pos) {
        this.position = new Position(pos.getRow(), pos.getCol());
        this.needRespawn = false;
        this.invulnerable = true;
        this.invulnerableTime = Config.RESPAWN_INVULNERABLE_TIME;
        this.moveCooldown = 0;
        this.targetPosition = null;
        this.queuedDirection = null;
        this.queuedBomb = false;
        this.isSlidingOnIce = false;
        this.slideDirection = null;
    }

    public boolean isDead() {
        return health.isDead();
    }

    public void addLife() {
        health.heal(1);
    }

    public void addBombCapacity() {
        bombInventory.addCapacity(1, Config.MAX_BOMB_CAPACITY);
    }

    public void addBlastRange() {
        if (blastRange < Config.MAX_BLAST_RANGE) blastRange++;
    }

    public void addSpeed() {
        speed = Math.min(speed * 1.5, Config.DEFAULT_SPEED * 2.0);
    }

    public void unlockRemote() {
        remoteUnlocked = true;
    }

    public void reset() {
        health.reset();
        bombInventory.reset(Config.DEFAULT_BOMB_CAPACITY, BombType.NORMAL);
        blastRange = Config.DEFAULT_BLAST_RANGE;
        speed = Config.DEFAULT_SPEED;
        invulnerable = false;
        invulnerableTime = 0;
        remoteUnlocked = false;
        canKick = Config.BOMB_KICK_ENABLED;
        direction = Direction.DOWN;
        moveCooldown = 0;
        targetPosition = null;
        queuedDirection = null;
        queuedBomb = false;
        isSlidingOnIce = false;
        slideDirection = null;
        needRespawn = false;
        position = new Position(spawnPoint.getRow(), spawnPoint.getCol());
        active = true;
    }

    public Direction getDirection() { return direction; }
    public HealthStats getHealth() { return health; }
    public int getLives() { return health.getLives(); }
    public BombInventory getBombInventory() { return bombInventory; }
    public int getBombCapacity() { return bombInventory.getCapacity(); }
    public int getActiveBombs() { return bombInventory.getActive(); }
    public int getBlastRange() { return blastRange; }
    public double getSpeed() { return speed; }
    public boolean isInvulnerable() { return invulnerable; }
    public boolean isRemoteUnlocked() { return remoteUnlocked; }
    public boolean canKick() { return canKick; }
    public void setCanKick(boolean v) { this.canKick = v; }
    public Position getSpawnPoint() { return spawnPoint; }
    public boolean isNeedRespawn() { return needRespawn; }
    public BombType getSelectedBombType() { return bombInventory.getSelectedType(); }
    /* pake selectBombType() aja biar aturan remote kecek */
    public void setSelectedBombType(BombType type) { selectBombType(type); }
    public void setInvulnerable(boolean v) { this.invulnerable = v; }
    public Position getTargetPosition() { return targetPosition; }
    public Direction getQueuedDirection() { return queuedDirection; }

    /* kick animation (B02) */
    public double getKickTime() { return kickTime; }
    public Direction getKickDirection() { return kickDirection; }
    public void setKick(Direction dir, double duration) {
        this.kickDirection = dir;
        this.kickTime = duration;
    }
    public void updateKickTime(double deltaTime) {
        if (kickTime > 0) kickTime -= deltaTime;
    }
    public boolean isKicking() { return kickTime > 0; }

    /* ice sliding (F07.2) */
    public boolean isSlidingOnIce() { return isSlidingOnIce; }
    public Direction getSlideDirection() { return slideDirection; }
    public void startIceSlide(Direction dir) {
        this.isSlidingOnIce = true;
        this.slideDirection = dir;
        this.queuedDirection = null;
    }
    public void stopIceSlide() {
        this.isSlidingOnIce = false;
        this.slideDirection = null;
    }

    @Override
    public void onCollide(Entity other) {
        /* Single Dispatch: TODO pertimbangkan apakah ini lebih baik or no */
        /* Explosion ga di sini lagi, udah diurus GameLoop pakai tile ledakan */
        /* F05: kontak dengan enemy = -1 nyawa, kecuali enemy-nya lagi ga berbahaya (misal Mantis saat Wall Crawl) */
        /* tiap Enemy yg mutusin sendiri lewat dealsContactDamage (materi Polymorphism) */
        if (other instanceof Enemy enemy && enemy.dealsContactDamage()) {
            takeDamage();
        }
    }

    @Override
    public void update(double deltaTime) {
        if (moveCooldown > 0) {
            moveCooldown -= deltaTime;
            if (moveCooldown <= 0) {
                moveCooldown = 0;
                if (targetPosition != null) {
                    /* cooldown selesai, commit posisi ke target */
                    position = new Position(targetPosition.getRow(), targetPosition.getCol());
                    targetPosition = null;
                }
            }
        }
        if (invulnerableTime > 0) {
            invulnerableTime -= deltaTime;
            if (invulnerableTime <= 0) {
                invulnerableTime = 0;
                invulnerable = false;
            }
        }
        updateKickTime(deltaTime);
    }

    /* dipanggil GameLoop setelah update agar belokan/bomb buffered langsung lanjut */
    public void continueQueuedMove(CollisionChecker checker) {
        if (checker == null || !isActive() || moveCooldown > 0 || targetPosition != null) return;
        if (queuedBomb) {
            /* bomb ditunda sampai tile benar-benar commit */
            return;
        }
        Direction desired = queuedDirection;
        queuedDirection = null;
        if (desired == null) return;
        this.direction = desired;
        if (checker.canMove(position, desired, this)) {
            targetPosition = desired.deltaPosition().add(position);
            moveCooldown = getStepTime();
        }
    }

    @Override
    public boolean applyExplosion(int damage, List<Position> affectedTiles) {
        /* player cuma kehilangan 1 nyawa berapapun damage bomb-nya */
        if (invulnerable || affectedTiles == null) return false;
        for (Position tile : affectedTiles) {
            if (position.isSameTile(tile)) {
                return takeDamage();
            }
        }
        return false;
    }

    @Override
    public boolean blocksMovement() {
        return false;
    }
}
