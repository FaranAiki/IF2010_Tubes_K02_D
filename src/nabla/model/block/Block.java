package nabla.model.block;

import nabla.model.Entity;
import nabla.model.powerup.PowerUp;
import nabla.type.BombType;
import nabla.type.BlockType;
import nabla.util.Position;

/**
 * Block adalah objek map yang menghalangi pergerakan dan penyebaran Explosion (F04).
 * Termasuk Entity karena menimpa Tile.
 * <p>
 * Semua jenis block menghentikan penyebaran Explosion; apakah block ikut hancur
 * ditentukan oleh {@link #isDestructibleByBombType(BombType)}.
 * <ul>
 *   <li><b>Factory Method</b>: buat block melalui {@link BlockFactory}, bukan langsung {@code new}.</li>
 *   <li><b>Polymorphism</b>: setiap subclass meng-override {@link #isDestructibleByBombType(BombType)}
 *       dan {@link #destroy()}, sehingga pemanggil tidak perlu if-else berdasarkan jenis block.</li>
 * </ul>
 */
public abstract class Block extends Entity {
    protected final BlockType type;
    protected PowerUp containedPowerUp;

    protected Block(BlockType type, Position position) {
        super(position);
        this.type = type;
    }

    /**
     * Cek apakah block hancur jika terkena Explosion dari bomb berjenis tertentu.
     *
     * @param bombType jenis bomb sumber Explosion
     * @return {@code true} jika block hancur oleh Explosion tersebut
     */
    public abstract boolean isDestructibleByBombType(BombType bombType);

    /**
     * Hancurkan block (menonaktifkan block jika memang bisa dihancurkan).
     */
    public abstract void destroy();

    @Override
    public boolean blocksMovement() {
        return isActive();
    }

    /**
     * Simpan Power-Up di dalam block (F04.2.2.3).
     */
    public void setContainedPowerUp(PowerUp powerUp) {
        this.containedPowerUp = powerUp;
    }

    public PowerUp getContainedPowerUp() { return containedPowerUp; }

    public BlockType getType() { return type; }

    @Override
    public void deactivate() {
        super.deactivate();
    }

    @Override
    public void update(double deltaTime) {
        /* Block tidak butuh update otomatis */
    }
}
