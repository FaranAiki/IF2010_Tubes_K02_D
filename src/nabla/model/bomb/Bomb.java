package nabla.model.bomb;
import nabla.model.Entity;
import nabla.singleton.Config;
import nabla.type.BombType;
import nabla.util.Direction;
import nabla.util.Position;
import nabla.util.IUpdatable;

/**
 * Bomb sebagai senjata utama player (F02).
 * <p>
 * <ul>
 *   <li><b>Design Pattern Template Method</b> {@link #update(double)} adalah template yang diatur
 *       oleh kelas induk. Subclass hanya override method yang diperlukan
 *       (misalnya fuse countdown).</li>
 *   <li><b>Design Pattern Factory Method</b> Pembuatan bom dilakukan oleh {@link BombFactory},
 *       bukan langsung {@code new NormalBomb(...)}. Jadi kita bisa tambahkan
 *       bom baru tanpa ubah code caller.</li>
 * </ul>
 * Bomb juga bisa ditendang (B02), lihat {@link #kick(Direction)}.
 * Geraknya sendiri diurus GameLoop karena butuh CollisionChecker.
 */
public abstract class Bomb extends Entity implements IUpdatable {
    protected final BombType type;
    /* Entity bukan Player karena siapa tau mau diekstend ada enemy yg bisa punya bomb */
    protected final ICanUseBomb owner;
    protected double fuseTime;     /* detik, tersisa sebelum ledak */
    protected boolean triggered;   /* true jika sudah dipicu (chain reaction) */
    protected boolean exploded;    /* biar 1 bomb cuma 1 explosion */
    protected int blastRange;
    protected int damage;

    /* B02 bomb kick */
    protected Direction kickDirection = null;
    protected double kickProgress = 0;

    protected Bomb(BombType type, ICanUseBomb owner, Position position, double fuseTime, int blastRange, int damage) {
        super(new Position(position.getRow(), position.getCol()));
        this.type = type;
        this.owner = owner;
        this.fuseTime = fuseTime;
        this.blastRange = blastRange;
        this.damage = damage;
    }

    public void update(double deltaTime) {
        if (!isActive()) return;
        if (triggered) {
            /* Sudah dipicu, ledakkan */
            onDetonate();
            exploded = true;
            kickDirection = null;
            deactivate();
            return;
        }
        /* Fuse countdown (hanya untuk bom yang punya fuse time), tetap jalan walau lagi ditendang */
        if (hasFuse()) {
            fuseTime -= deltaTime;
            if (fuseTime <= 0) {
                fuseTime = 0;
                triggered = true;
            }
        }
    }

    protected boolean hasFuse() {
        return true;
    }

    public void trigger() {
        if (!isActive()) return;
        triggered = true;
    }

    protected abstract void onDetonate();

    public Explosion createExplosion() {
        return new Explosion(new Position(position.getRow(), position.getCol()), blastRange, owner,
                Config.EXPLOSION_DURATION, type, damage);
    }

    /* ===== B02 Bomb Kick ===== */

    public void kick(Direction dir) {
        if (!isActive() || triggered || dir == null) return;
        kickDirection = dir;
        kickProgress = 0;
    }

    public boolean isMoving() {
        return kickDirection != null;
    }

    public void stopMoving() {
        kickDirection = null;
        kickProgress = 0;
    }

    public Direction getKickDirection() { return kickDirection; }

    /**
     * Tambah progres gerak, return true kalau udah waktunya pindah 1 tile.
     */
    public boolean advanceKick(double deltaTime) {
        if (!isMoving()) return false;
        kickProgress += deltaTime * Config.BOMB_KICK_SPEED;
        if (kickProgress >= 1.0) {
            kickProgress -= 1.0;
            return true;
        }
        return false;
    }

    public void moveTo(Position pos) {
        this.position = new Position(pos.getRow(), pos.getCol());
    }

    public BombType getType() { return type; }

    public ICanUseBomb getOwner() { return owner; }

    public double getFuseTime() { return fuseTime; }

    public boolean isTriggered() { return triggered; }

    public boolean hasExploded() { return exploded; }

    public int getBlastRange() { return blastRange; }

    public int getDamage() { return damage; }

    @Override
    public boolean blocksMovement() {
        return isActive(); /* bom aktif menghalangi pergerakan */
    }
}
