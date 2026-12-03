package nabla.model.enemy.movement;

import nabla.model.Player;
import nabla.model.enemy.Enemy;
import nabla.model.enemy.EnemyContext;
import nabla.util.Direction;

import java.util.Optional;

/**
 * Chase Behavior sebagai perilaku chase Normal Enemy (F05.2).
 * <p>
 * Punya dua kondisi: {@link State#PATROL} saat player di luar jarak deteksi, dan
 * {@link State#CHASE} saat player masuk jarak deteksi (default 3 tile, Manhattan seperti
 * {@code Position.distanceTo}). Saat PATROL, gerak didelegasikan ke {@link PatrolBehavior}.
 * Player yang sedang kebal (setelah respawn) dianggap di luar jarak deteksi, jadi enemy
 * kembali PATROL dan tidak menunggui titik spawn.
 * <ul>
 *   <li><b>Composition</b> ChaseBehavior memegang PatrolBehavior sebagai field, bukan mewarisinya.</li>
 * </ul>
 */
public class ChaseBehavior implements MovementBehavior {

    /** Kondisi Chase Enemy (F05.2). */
    public enum State { PATROL, CHASE }

    public static final int DEFAULT_DETECT_RANGE = 3;

    private final PatrolBehavior patrol;
    private final int detectRange;
    private State state = State.PATROL;

    public ChaseBehavior(PatrolBehavior patrol, int detectRange) {
        this.patrol = patrol;
        this.detectRange = detectRange;
    }

    @Override
    public Optional<Direction> nextStep(Enemy self, EnemyContext context) {
        Player player = context.getPlayer();
        /* player yang sedang kebal (masa respawn) dianggap di luar jarak deteksi */
        boolean inRange = player != null && player.isActive() && !player.isDead()
                && !player.isInvulnerable()
                && self.getPosition().distanceTo(player.getPosition()) <= detectRange;
        state = inRange ? State.CHASE : State.PATROL;

        if (state == State.CHASE) {
            return Pathfinder.nextStep(self.getPosition(), player.getPosition(), context, self);
        }
        return patrol.nextStep(self, context);
    }

    @Override
    public boolean isChasing() {
        return state == State.CHASE;
    }

    public State getState() { return state; }
    public int getDetectRange() { return detectRange; }
}
