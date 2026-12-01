package nabla.model.powerup;

import nabla.model.Entity;
import nabla.model.Player;
import nabla.type.PowerUpType;
import nabla.util.Position;

/**
 * Power-Up item yang memberikan peningkatan kemampuan (F06).
 * <p>
 * Muncul setelah Destructible Block dihancurkan (30% peluang) atau ditempatkan pada lokasi tertentu.
 * Efek diterapkan oleh power-up saat collide dengan Player.
 * <p>
 * Buat objek lewat {@link PowerUpFactory}, bukan langsung {@code new}.
 */
public abstract class PowerUp extends Entity {
    /* Jenis Power-Up (F06.1), tetap selama objek hidup */
    protected final PowerUpType type;

    protected PowerUp(PowerUpType type, Position position) {
        super(position);
        this.type = type;
    }

    protected abstract void apply(Player player);

    /** @return jenis Power-Up ini (F06.1) */
    public PowerUpType getType() { return type; }

    /**
     * Hanya Player yang bisa mengambil Power-Up (F06.3). Setelah diambil Power-Up
     * dinonaktifkan sehingga dihapus dari map oleh GameLoop.
     */
    @Override
    public void onCollide(Entity other) {
        if (isActive() && other instanceof Player player) {
            apply(player);
            deactivate();
        }
    }

    @Override
    public void update(double deltaTime) {
        /* PowerUp tidak butuh update otomatis */
    }

    @Override
    public boolean blocksMovement() {
        return false;
    }
}
