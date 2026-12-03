package nabla.model.enemy.movement;

import nabla.model.enemy.Enemy;
import nabla.model.enemy.EnemyContext;
import nabla.util.Direction;

import java.util.Optional;

/**
 * Movement Behavior sebagai cara Normal Enemy memilih langkah berikutnya (F05.2).
 * <p>
 * <ul>
 *   <li><b>Design Pattern Strategy</b> NormalEnemy memegang satu MovementBehavior dan
 *       mendelegasikan keputusan gerak ke sini. Perilaku baru cukup ditambah sebagai kelas baru.</li>
 *   <li><b>Prinsip Open/Closed</b> NormalEnemy tidak perlu diubah tiap ada perilaku gerak baru.</li>
 * </ul>
 */
public interface MovementBehavior {

    /** Tentukan arah langkah berikutnya, kosong kalau enemy diam dulu tick ini. */
    Optional<Direction> nextStep(Enemy self, EnemyContext context);

    /** True kalau enemy sedang mengejar player (dipakai renderer untuk sprite). */
    default boolean isChasing() {
        return false;
    }
}
