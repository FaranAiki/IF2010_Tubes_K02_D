package nabla.game;

import nabla.ui.SoundEvent;

/**
 * Listener event gameplay untuk audio/UI side effects.
 */
public interface GameEventListener {
    void onSound(SoundEvent event);
}
