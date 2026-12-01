package nabla.model.bomb;

import nabla.model.Entity;
import nabla.singleton.Config;
import nabla.type.BombType;
import nabla.util.Position;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Explosion sebagai efek ledakan (F03).
 * <p>
 * <b>Design Pattern Explosion adalah data holder</b> yang diatur oleh GameLoop.
 * Ledakan menyebar ke 4 arah dan berhenti ketika mengenai block (F03.2).
 * Tile yang kena dihitung sekali sama GameLoop waktu bomb meledak lalu disimpan di sini
 * (biar renderer juga bisa gambar apinya).
 * <p>
 * Reinforced Block hanya bisa dihancurkan oleh ledakan dari Pumped Bomb.
 */
public class Explosion extends Entity {
    private final int blastRange;
    private final ICanUseBomb owner;
    private final BombType bombType;
    private double duration;     /* detik tersisa TODO: make sure di GUI ini tuh keliatan */
    private boolean applied;      /* true jika block destruction sudah diproses */
    private final int damage;

    private List<Position> tiles = new ArrayList<>();
    /* entity yg udah kena ledakan ini, biar ga kena damage berulang (F01.2.2) */
    private final Set<Entity> alreadyHit = new HashSet<>();

    public Explosion(Position position, int blastRange, ICanUseBomb owner, double duration, BombType bombType, int damage) {
        super(position);
        this.blastRange = blastRange;
        this.owner = owner;
        this.bombType = bombType;
        this.duration = duration;
        this.applied = false;
        this.damage = damage;
    }

    public Explosion(Position position, int blastRange, ICanUseBomb owner, double duration, BombType bombType) {
        this(position, blastRange, owner, duration, bombType, 1);
    }

    public Explosion(Position position, int blastRange, ICanUseBomb owner, double duration) {
        this(position, blastRange, owner, duration, BombType.NORMAL, 1);
    }

    public Explosion(Position position, int blastRange, ICanUseBomb owner) {
        this(position, blastRange, owner, Config.EXPLOSION_DURATION, BombType.NORMAL, 1);
    }

    @Override
    public void update(double deltaTime) {
        if (!isActive()) return;
        duration -= deltaTime;
        if (duration <= 0) {
            duration = 0;
            deactivate();
        }
    }

    public boolean covers(Position pos) {
        if (pos == null) return false;
        for (Position p : tiles) {
            if (p.isSameTile(pos)) return true;
        }
        return false;
    }

    /**
     * @return true kalau entity ini belum pernah kena ledakan ini (lalu ditandai)
     */
    public boolean markHit(Entity e) {
        return alreadyHit.add(e);
    }

    public boolean wasHit(Entity e) {
        return alreadyHit.contains(e);
    }

    public void setTiles(List<Position> tiles) {
        this.tiles = new ArrayList<>(tiles);
    }

    public List<Position> getTiles() { return tiles; }

    public int getBlastRange() { return blastRange; }

    public ICanUseBomb getOwner() { return owner; }

    public BombType getBombType() { return bombType; }

    public double getDuration() { return duration; }

    public boolean isApplied() { return applied; }

    public void setApplied(boolean v) { this.applied = v; }

    public int getDamage() { return damage; }
}
