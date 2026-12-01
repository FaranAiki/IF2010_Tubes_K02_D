package nabla.model.powerup;

import nabla.type.PowerUpType;
import nabla.util.Position;

import java.util.Random;

/**
 * Factory Method Pattern -- factory untuk membuat Power-Up (F06).
 * <p>
 * <b>Design Pattern Open/Closed</b>. Tambah jenis Power-Up baru cukup di sini
 * dan di {@link PowerUpType}.
 */
public final class PowerUpFactory {
    /** Peluang Destructible Block berisi Power-Up (F04.2.2.3, F06.3). */
    public static final double DROP_CHANCE = 0.30;

    private PowerUpFactory() {}

    /**
     * Buat Power-Up sesuai jenisnya.
     *
     * @param type     jenis Power-Up
     * @param position posisi Power-Up; disalin agar tidak berbagi objek {@link Position}
     *                 (Position mutable)
     * @return Power-Up baru yang aktif
     * @throws IllegalArgumentException jika {@code type} null atau tidak dikenal
     */
    public static PowerUp create(PowerUpType type, Position position) {
        if (type == null) {
            throw new IllegalArgumentException("Tipe Power-Up tidak boleh null");
        }
        Position pos = new Position(position.getRow(), position.getCol());
        switch (type) {
            case BOMB_UP:
                return new BombUpPowerUp(pos);
            case FIRE_UP:
                return new FireUpPowerUp(pos);
            case SPEED_UP:
                return new SpeedUpPowerUp(pos);
            case REMOTE_DETONATOR:
                return new RemoteDetonatorPowerUp(pos);
            case HEART:
                return new HeartPowerUp(pos);
            default:
                throw new IllegalArgumentException("Tipe Power-Up tidak dikenal: " + type);
        }
    }

    /**
     * Undi isi Destructible Block: dengan peluang {@value #DROP_CHANCE} menghasilkan
     * Power-Up, jenisnya dipilih acak merata dari semua {@link PowerUpType}.
     *
     * @param random   sumber acak; berikan seed tetap untuk hasil yang bisa diulang
     * @param position posisi block yang akan berisi Power-Up
     * @return Power-Up baru, atau {@code null} jika block kosong
     */
    public static PowerUp randomDrop(Random random, Position position) {
        if (random.nextDouble() >= DROP_CHANCE) {
            return null;
        }
        PowerUpType[] types = PowerUpType.values();
        return create(types[random.nextInt(types.length)], position);
    }
}
