package nabla.model.collision;

import nabla.model.world.Map;
import nabla.model.Entity;
import nabla.model.powerup.PowerUp;
import nabla.type.TileType;
import nabla.util.Direction;
import nabla.util.Position;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Collision checker untuk mengecek apakah suatu posisi dapat dilalui dan entitas yang bertabrakan.
 * <p>
 * Menyediakan aturan umum untuk block penghalang, batas map, dan entity lain
 * yang menghalangi pergerakan atau memicu respons collision.
 */
public class CollisionChecker {
    private final Map map;
    /* Game yang menentukan siapa saja entitas collidable
     * sehingga CollisionChecker nurut aja sama game */
    private final Supplier<List<Entity>> collidablesSupplier;

    /* pake supplier karena collidablesSupplier itu fungsi bkn objek itu sendiri */
    public CollisionChecker(Map map, Supplier<List<Entity>> collidablesSupplier) {
        this.map = map;
        this.collidablesSupplier = collidablesSupplier;
    }

    public boolean canMove(Position current, Direction direction) {
        return canMove(current, direction, null);
    }

    public boolean canMove(Position current, Direction direction, Entity mover) {
        Position target = direction.deltaPosition().add(current);
        return isWalkable(target, mover);
    }

    /**
     * Cek tile bisa diinjak atau ngga (F01.2.1).
     * Penghalang: batas map, Gate tertutup, dan entity yang blocksMovement
     * (block, bomb aktif, enemy, boss).
     */
    public boolean isWalkable(Position target, Entity mover) {
        if (!isInside(target)) {
            return false;
        }
        if (getTileAt(target) == TileType.GATE_CLOSED) {
            return false;
        }

        for (Entity entity: collidablesSupplier.get()) {
            if (entity == null || entity == mover) continue;
            if (entity.isActive() && entity.blocksMovement() && entity.getPosition() != null
                    && entity.getPosition().isSameTile(target)) {
                /* Bomb yang sedang ditendang tidak menghalangi gerakan player. */
                if (mover instanceof nabla.model.Player && entity instanceof nabla.model.bomb.Bomb bomb && bomb.isMoving()) {
                    continue;
                }
                return false;
            }
        }

        return true;
    }

    public boolean isInside(Position pos) {
        return pos != null && pos.getRow() >= 0 && pos.getRow() < map.getHeight()
                && pos.getCol() >= 0 && pos.getCol() < map.getWidth();
    }

    public List<Entity> getCollisionsAt(Position pos, Entity mover) {
        List<Entity> collisions = new ArrayList<>();
        for (Entity entity : collidablesSupplier.get()) {
            if (entity == null || entity == mover) continue;
            if (entity.isActive() && entity.getPosition() != null && entity.getPosition().isSameTile(pos)) {
                collisions.add(entity);
            }
        }
        return collisions;
    }

    public void resolveCollisions(Entity mover, Position pos) {
        if (mover == null || pos == null) return;
        for (Entity other: getCollisionsAt(pos, mover)) {
            if (other instanceof PowerUp) {
                other.onCollide(mover);
            } else {
                mover.onCollide(other);
            }
        }
    }

    public TileType getTileAt(Position pos) {
        if (!isInside(pos)) {
            return null;
        }
        return map.getTiles()[pos.getRow()][pos.getCol()];
    }
}
