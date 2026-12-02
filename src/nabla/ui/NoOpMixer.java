package nabla.ui;

import nabla.game.Game;
import nabla.type.GameState;

/**
 * Mixer no-op untuk mode UI tanpa audio.
 */
public class NoOpMixer implements IMixer {
    private volatile boolean running = false;

    @Override
    public void start() {
        running = true;
    }

    @Override
    public void stop() {
        running = false;
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public void sync(GameState state, Game game) {
        /* no-op */
    }

    @Override
    public void play(SoundEvent event) {
        /* no-op */
    }
}
