package nabla.ui;

import nabla.game.Game;
import nabla.type.GameState;

/**
 * Interface untuk audio mixer/BGM game.
 * <p>
 * Seperti IRenderer/IController, IMixer punya lifecycle sendiri.
 * Implementasi memilih musik berdasarkan state game dan memainkan SFX event.
 */
public interface IMixer {
    void start();

    void stop();

    boolean isRunning();

    /**
     * Sinkronkan musik dengan state game saat ini.
     * Implementasi harus idempotent dan murah dipanggil berkala.
     */
    void sync(GameState state, Game game);

    default void play(SoundEvent event) {
    }
}
