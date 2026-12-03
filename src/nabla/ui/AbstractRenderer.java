package nabla.ui;

import nabla.game.Game;
import nabla.type.GameState;
import nabla.singleton.Config;

/**
 * Base class untuk renderer immediate-mode (CLI, Swing).
 * <p>
 * Renderer punya thread sendiri dan hanya fokus pada rendering state permainan
 * dari {@link Game}. Subclass hanya perlu mengimplementasikan method render-nya.
 */
public abstract class AbstractRenderer implements IRenderer {
    protected final Game game;
    protected volatile boolean running = false;
    private Thread thread;

    protected AbstractRenderer(Game game) {
        this.game = game;
    }

    public final void start() {
        if (running) {
            return;
        }
        running = true;
        thread = new Thread(this::renderLoop, "Renderer-" + getClass().getSimpleName());
        thread.start();
    }

    public final void stop() {
        running = false;
        if (thread != null) {
            thread.interrupt();
            try {
                thread.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        renderExitMessage();
    }

    public final boolean isRunning() {
        return running;
    }

    public final Game getGame() {
        return game;
    }

    @Override
    public abstract void renderGame(Game game);

    /* ---- immediate-mode methods (implemented by subclasses) ---- */

    protected abstract void renderMenu();

    protected abstract void renderHowToPlay();

    protected abstract void renderGameOver(GameState state);

    protected abstract void renderGameOverOptions();

    protected abstract void renderPaused();

    protected abstract void renderInvalidChoice();

    protected abstract void renderExitMessage();

    /* ---- render loop ---- */

    private void renderLoop() {
        while (running) {
            GameState state = game.getGameState();
            switch (state) {
                /* CLI/Swing belum punya layar karakter, tampilkan menu daripada papan permainan */
                case MENU, CHARACTER -> renderMenu();
                case HOW_TO_PLAY -> renderHowToPlay();
                case PAUSED -> renderPaused();
                case WIN, LOSE -> {
                    renderGameOver(state);
                    renderGameOverOptions();
                }
                default -> renderGame(game);
            }
            sleepFrame();
        }
    }

    private void sleepFrame() {
        try {
            Thread.sleep(Config.SLEEPING_THREAD);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            running = false;
        }
    }
}
