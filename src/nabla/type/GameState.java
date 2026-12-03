package nabla.type;

/**
 * State keseluruhan permainan.
 * <p>
 * Sesuai dengan F09.2
 */
public enum GameState {
    /** Menu utama. */
    MENU,
    /** Sedang bermain. */
    PLAYING,
    /** Permainan jeda. */
    PAUSED,
    /** How to play. */
    HOW_TO_PLAY,
    /** Map maker (editor peta). */
    MAP_MAKER,
    /** Layar custom character (pilih rompi dan perlengkapan). */
    CHARACTER,
    /** Pemenang. */
    WIN,
    /** Kalah. */
    LOSE
}