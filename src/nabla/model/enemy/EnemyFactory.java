package nabla.model.enemy;

import nabla.model.enemy.movement.ChaseBehavior;
import nabla.model.enemy.movement.MovementBehavior;
import nabla.model.enemy.movement.PatrolBehavior;
import nabla.type.EnemyBehavior;
import nabla.util.Position;

import java.util.Random;

/**
 * EnemyFactory sebagai pembuat enemy (F00.2, F05).
 * <p>
 * <ul>
 *   <li><b>Design Pattern Simple Factory</b> (static factory method) Game tidak perlu tahu cara
 *       merakit MovementBehavior, jalur patrol, atau serangan boss. Mirip BombFactory dan BlockFactory.</li>
 * </ul>
 */
public final class EnemyFactory {
    /* kecepatan dalam tile per detik, player bergerak 4 tile per detik di kecepatan dasar */
    public static final double PATROL_SPEED = 2.0;
    public static final double CHASE_SPEED = 2.5;
    /** Jeda (detik) sebelum Normal Enemy mulai bergerak setelah spawn, mencegah spawn-camping. */
    public static final double START_DELAY = 2.0;

    private EnemyFactory() {
    }

    /**
     * Tipe enemy untuk spawn dengan {@code index} (mulai dari 0): index ganjil jadi CHASE, sisanya
     * PATROL (3 patrol + 2 chase dari 5 spawn, F05.2 membebaskan komposisinya).
     */
    public static EnemyBehavior behaviorForIndex(int index) {
        return index % 2 == 1 ? EnemyBehavior.CHASE : EnemyBehavior.PATROL;
    }

    public static NormalEnemy createNormal(Position spawn, EnemyBehavior type, EnemyContext ctx) {
        Position start = copy(spawn);
        PatrolBehavior patrol = new PatrolBehavior(PatrolBehavior.longestCorridor(start, ctx));
        MovementBehavior movement = type == EnemyBehavior.CHASE
                ? new ChaseBehavior(patrol, ChaseBehavior.DEFAULT_DETECT_RANGE)
                : patrol;
        double speed = type == EnemyBehavior.CHASE ? CHASE_SPEED : PATROL_SPEED;
        NormalEnemy enemy = new NormalEnemy(start, type, movement, speed);
        enemy.setContext(ctx);
        enemy.setStartDelay(START_DELAY);
        return enemy;
    }

    public static Hatchling createHatchling(Position spawn, EnemyContext ctx) {
        Hatchling h = new Hatchling(copy(spawn));
        h.setContext(ctx);
        return h;
    }

    /** Boss untuk map White Glacier: Mantis. */
    public static BossEnemy createBoss(Position spawn, EnemyContext ctx, Random random) {
        Mantis mantis = new Mantis(copy(spawn), random);
        mantis.setContext(ctx);
        return mantis;
    }

    private static Position copy(Position p) {
        return new Position(p.getRow(), p.getCol());
    }
}
