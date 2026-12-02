package nabla.model.enemy;

import nabla.model.enemy.movement.ChaseBehavior;
import nabla.model.enemy.movement.PatrolBehavior;
import nabla.type.EnemyBehavior;
import nabla.util.Position;

import java.util.Collections;

/**
 * Hatchling sebagai Normal Enemy tambahan yang dipanggil Mantis lewat Spiderling (F05.3.5).
 * <p>
 * Jalan mendekati player selama player hidup (jarak deteksi tak terbatas), kasih 1 damage kalau nyentuh.
 * <ul>
 *   <li><b>Inheritance</b> Hatchling turunan {@link NormalEnemy}, jadi ikut list enemy biasa:
 *       bisa mati kena ledakan, kasih 100 skor, dan harus dikalahkan sebelum menang.</li>
 * </ul>
 */
public class Hatchling extends NormalEnemy {
    public static final double SPEED = 3.0;

    public Hatchling(Position position) {
        super(position, EnemyBehavior.CHASE,
                new ChaseBehavior(new PatrolBehavior(Collections.emptyList()), Integer.MAX_VALUE),
                SPEED);
    }
}
