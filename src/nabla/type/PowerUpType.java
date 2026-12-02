package nabla.type;

/**
 * Jenis Power-Up yang dapat muncul di map.
 * <p>
 * Mengikuti F06.2 - Jenis Power-Up.
 */
public enum PowerUpType {
    /** Tambah kapasitas bom (+1, max 3) ('+'). */
    BOMB_UP('+'),
    /** Tambah jangkauan ledakan (+1, max 5) ('f'). */
    FIRE_UP('f'),
    /** Tambah kecepatan (+50%, max +100%) ('s', huruf kecil, beda dengan 'S' Switch). */
    SPEED_UP('s'),
    /** Buka Remote Bomb ('r'). */
    REMOTE_DETONATOR('r'),
    /** Tambah nyawa (+1, max 5) ('h', huruf kecil, beda dengan 'H' Lava). */
    HEART('h');

    /* Simbol pada layout map sesuai F07.2 Legenda */
    private final char symbol;

    PowerUpType(char symbol) {
        this.symbol = symbol;
    }

    public char powerUpToChar() {
        return symbol;
    }

    /**
     * Ubah simbol layout menjadi jenis Power-Up.
     * Perbandingan peka huruf besar/kecil, jadi 's' dan 'S' dianggap berbeda.
     *
     * @param c simbol pada layout
     * @return jenis Power-Up, atau {@code null} jika simbol bukan Power-Up
     */
    public static PowerUpType charToPowerUp(char c) {
        for (PowerUpType type : values()) {
            if (type.symbol == c) {
                return type;
            }
        }
        return null;
    }
}