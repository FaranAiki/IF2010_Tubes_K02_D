package nabla.model.enemy;

import nabla.model.enemy.movement.MovementBehavior;
import nabla.type.EnemyBehavior;
import nabla.util.Position;

/**
 * Normal Enemy sebagai musuh dasar (F05.2).
 * <p>
 * Tiap map punya tepat 5 Normal Enemy, masing-masing 1 nyawa. Tipenya PATROL atau CHASE
 * ({@link EnemyBehavior}), cara geraknya ada di {@link MovementBehavior}.
 * <ul>
 *   <li><b>Design Pattern Strategy</b> Keputusan gerak didelegasikan ke
 *       {@link MovementBehavior} (PatrolBehavior / ChaseBehavior).</li>
 *   <li><b>Composition</b> Nyawa di {@code HealthStats} (diwarisi dari {@link Enemy}).</li>
 * </ul>
 */
public class NormalEnemy extends Enemy {
    public static final int SCORE = 100;

    private final EnemyBehavior behavior;
    private final MovementBehavior movement;
    /* sisa jeda (detik) sebelum enemy mulai bergerak, mencegah spawn-camping */
    private double startDelay = 0;

    public NormalEnemy(Position position, EnemyBehavior behavior, MovementBehavior movement, double speed) {
        super(position, 1, speed, SCORE);
        this.behavior = behavior;
        this.movement = movement;
    }

    /**
     * Dipanggil EnemyLoop tiap tick: melangkah satu tile tiap {@code 1 / speed} detik.
     * Selama jeda mulai ({@link #getStartDelay()}) masih ada, enemy diam di tempat.
     */
    @Override
    public void update(double deltaTime) {
        if (!isActive() || context == null || movement == null) return;
        if (startDelay > 0) {
            startDelay = Math.max(0, startDelay - deltaTime);
            return;
        }
        if (!readyToStep(deltaTime)) return;
        movement.nextStep(this, context).ifPresent(this::tryStep);
    }

    /** Tipe yang ditentukan saat spawn (PATROL atau CHASE). */
    public EnemyBehavior getBehavior() { return behavior; }

    public MovementBehavior getMovement() { return movement; }

    /**
     * Atur jeda sebelum enemy mulai bergerak setelah spawn, supaya player sempat menjauh.
     *
     * @param seconds lama jeda dalam detik, nilai negatif dianggap 0
     */
    public void setStartDelay(double seconds) { this.startDelay = Math.max(0, seconds); }

    /** @return sisa jeda mulai dalam detik, 0 kalau enemy sudah boleh bergerak */
    public double getStartDelay() { return startDelay; }

    /** True kalau Chase Enemy sedang dalam kondisi CHASE. */
    public boolean isChasing() {
        return movement != null && movement.isChasing();
    }
}
