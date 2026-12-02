package nabla.model.enemy;

import nabla.model.collision.CollisionChecker;
import nabla.model.component.AttackStats;
import nabla.model.component.HealthStats;
import nabla.model.Entity;
import nabla.model.Player;
import nabla.type.EnemyBehavior;
import nabla.util.Direction;
import nabla.util.Position;
import java.util.List;

/**
 * Normal Enemy sebagai musuh dasar (F05.2).
 * <p>
 * Setiap map memiliki tepat 5 Normal Enemy. Masing-masing punya satu perilaku:
 * PATROL (selalu mengikuti jalur patrol) atau CHASE (player dalam 3 tile -> menyerang).
 * <p>
 * <ul>
 *   <li><b>Design Pattern Strategy Pattern</b> Perilaku (patrol/ chase) diatur oleh
 *       {@link EnemyBehavior} yang bisa diganti tanpa ubah class Enemy.</li>
 *   <li><b>Design Pattern Composition over Inheritance</b> Menggunakan komponen
 *       {@link HealthStats} untuk nyawa dan {@link AttackStats} untuk serangan.</li>
 * </ul>
 */
public class NormalEnemy extends Entity {
    private final EnemyBehavior behavior;
    private final HealthStats health = new HealthStats(1, 1);
    private final AttackStats attackStats = new AttackStats(1, 1.0);
    private final java.util.List<Position> patrolPath;
    private int patrolIndex = 0;
    private double speed;
    private int scoreValue = 100;

    public NormalEnemy(Position position, EnemyBehavior behavior,
                        java.util.List<Position> patrolPath, double speed) {
        super(position);
        this.behavior = behavior;
        this.patrolPath = patrolPath != null ? patrolPath : new java.util.ArrayList<>();
        this.speed = speed;
    }

    @Override
    public void update(double deltaTime) {
        /* Movement dihandle oleh GameLoop.updateEnemy */
        if (!isActive()) return;
        attackStats.update(deltaTime);
    }

    public void updateEnemy(double deltaTime, Player player, CollisionChecker checker) {
        if (!isActive()) return;
        update(deltaTime);

        if (behavior == EnemyBehavior.CHASE && player != null && player.isActive()
                && position.distanceTo(player.getPosition()) <= 3) {
            moveToward(player.getPosition(), checker);
            return;
        }

        if (!patrolPath.isEmpty()) {
            Position target = patrolPath.get(patrolIndex);
            if (position.isSameTile(target)) {
                patrolIndex = (patrolIndex + 1) % patrolPath.size();
            } else {
                moveToward(target, checker);
            }
        }
    }

    private void moveToward(Position target, CollisionChecker checker) {
        Direction dir = null;
        if (target.getRow() > position.getRow()) dir = Direction.DOWN;
        else if (target.getRow() < position.getRow()) dir = Direction.UP;
        else if (target.getCol() > position.getCol()) dir = Direction.RIGHT;
        else if (target.getCol() < position.getCol()) dir = Direction.LEFT;
        if (dir == null) return;
        if (checker != null && checker.canMove(position, dir, this)) {
            position = dir.deltaPosition().add(position);
            checker.resolveCollisions(this, position);
        }
    }

    public void takeDamage(int amount) {
        if (health.takeDamage(amount)) {
            deactivate();
        }
    }

    public boolean isDead() {
        return health.isDead();
    }

    public EnemyBehavior getBehavior() { return behavior; }
    public HealthStats getHealth() { return health; }
    public AttackStats getAttackStats() { return attackStats; }
    public java.util.List<Position> getPatrolPath() { return patrolPath; }
    public int getPatrolIndex() { return patrolIndex; }
    public void setPatrolIndex(int i) { patrolIndex = i; }
    public double getSpeed() { return speed; }
    public int getScoreValue() { return scoreValue; }

    @Override
    public boolean blocksMovement() {
        return isActive();
    }

    @Override
    public boolean applyExplosion(int damage, List<Position> affectedTiles) {
        if (!isActive() || affectedTiles == null) return false;
        for (Position tile : affectedTiles) {
            if (position.isSameTile(tile)) {
                takeDamage(damage);
                return true;
            }
        }
        return false;
    }
}
