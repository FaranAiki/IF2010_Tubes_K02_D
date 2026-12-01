package nabla.ui;

import nabla.game.Game;

/**
 * Interface untuk renderer game.
 * <p>
 * Minimal contract shared by all renderers (JavaFX, CLI, Swing).
 * Renderer bertanggung jawab penuh atas siklus hidup rendering-nya sendiri
 * ({@link #start()}/{@link #stop()}) dan membaca state permainan dari
 * {@link Game}.
 */
public interface IRenderer {
    void start();

    void stop();

    boolean isRunning();

    Game getGame();

    void renderGame(Game game);
}
