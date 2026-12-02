package nabla.model.enemy;

import nabla.model.Entity;
import nabla.model.component.HealthStats;
import nabla.util.Direction;
import nabla.util.Position;

import java.util.List;

/**
 * Enemy sebagai kelas dasar semua musuh (F05.1).
 * <p>
 * Normal Enemy, Hatchling, dan Boss semuanya turunan kelas ini. Atribut wajib F05.1
 * (position, health, speed, scoreValue, active) dan logika yang sama (kena damage, mati,
 * gerak satu tile) ada di sini.
 * <ul>
 *   <li><b>Inheritance</b> dan Polymorphism: Player cukup anggap semuanya {@code Enemy}
 *       (onCollide), perilaku spesifik ada di subclass.</li>
 *   <li><b>Composition</b> Nyawa disimpan di komponen {@link HealthStats}.</li>
 * </ul>
 */
public abstract class Enemy extends Entity {
    protected final HealthStats health;
    /* kecepatan dalam tile per detik */
    protected final double speed;
    protected final int scoreValue;
    protected EnemyContext context;

    private double moveTimer = 0;

    protected Enemy(Position position, int maxHealth, double speed, int scoreValue) {
        super(position);
        this.health = new HealthStats(maxHealth, maxHealth);
        this.speed = speed;
        this.scoreValue = scoreValue;
    }

    /** Dipasang oleh {@link EnemyFactory} setelah enemy dibuat. */
    public void setContext(EnemyContext context) {
        this.context = context;
    }

    /**
     * Kurangi health. Enemy yang health-nya habis dinonaktifkan dan nanti dibuang GameLoop.
     * Tidak berefek kalau {@link #canBeDamaged()} false (misalnya boss yang tidak rentan).
     */
    public void takeDamage(int amount) {
        if (!canBeDamaged() || amount <= 0) return;
        if (health.takeDamage(amount)) {
            deactivate();
        }
        onDamaged();
    }

    /** Hook untuk subclass setelah menerima damage (dipakai boss untuk ganti fase). */
    protected void onDamaged() {
    }

    /** Normal Enemy selalu bisa diserang selama aktif (F03.2.5). */
    public boolean canBeDamaged() {
        return isActive();
    }

    /** Apakah menyentuh enemy ini mengurangi nyawa player (F05, F01.2.2). */
    public boolean dealsContactDamage() {
        return isActive();
    }

    public boolean isDead() {
        return health.isDead();
    }

    @Override
    public boolean applyExplosion(int damage, List<Position> affectedTiles) {
        if (!isActive() || affectedTiles == null || !affectedTiles.contains(position)) return false;
        takeDamage(damage);
        return true;
    }

    @Override
    public boolean blocksMovement() {
        return isActive();
    }

    /**
     * Timer gerak berbasis speed: enemy hanya melangkah tiap {@code 1 / speed} detik,
     * bukan setiap tick (tick = 1/60 detik).
     *
     * @return true kalau sudah waktunya melangkah satu tile
     */
    protected boolean readyToStep(double dt) {
        if (speed <= 0) return false;
        moveTimer += dt;
        double interval = 1.0 / speed;
        if (moveTimer < interval) return false;
        moveTimer -= interval;
        return true;
    }

    /** Coba pindah satu tile ke arah {@code dir}. */
    protected boolean tryStep(Direction dir) {
        if (dir == null || context == null) return false;
        Position next = dir.deltaPosition().add(position);
        if (!context.isWalkable(next, this)) return false;
        position = next;
        return true;
    }

    /** Pindah langsung ke tile tertentu (lompatan / perpindahan boss). */
    public void moveTo(Position target) {
        if (target != null) {
            position = new Position(target.getRow(), target.getCol());
        }
    }

    public HealthStats getHealth() { return health; }
    public double getSpeed() { return speed; }
    public int getScoreValue() { return scoreValue; }
}
