package nabla.controller;

import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import nabla.game.Game;
import nabla.type.GameState;
import nabla.ui.javafx.JavaFXSceneHolder;
import nabla.util.Direction;

public class JavaFXController extends AbstractController {
    public JavaFXController(Game game) {
        super(game);
    }

    @Override
    protected void onStart() {
        /* Scene dibuat renderer di FX thread, tunggu sampai siap */
        Scene scene;
        while ((scene = JavaFXSceneHolder.getScene()) == null && running) {
            sleepFrame();
        }
        if (scene != null) {
            scene.addEventFilter(KeyEvent.KEY_PRESSED, this::onKeyPressed);
        }
    }

    private void onKeyPressed(KeyEvent e) {
        GameState state = getGameState();
        KeyCode k = e.getCode();
        if (k == KeyCode.ESCAPE) {
            switch (state) {
                case PLAYING -> setGameState(GameState.PAUSED);
                case PAUSED -> setGameState(GameState.PLAYING);
                case HOW_TO_PLAY, MAP_MAKER -> setGameState(GameState.MENU);
                default -> { }
            }
            e.consume();
            return;
        }
        if (state != GameState.PLAYING) return;
        switch (k) {
            case W, UP -> game.movePlayer(Direction.UP);
            case S, DOWN -> game.movePlayer(Direction.DOWN);
            case A, LEFT -> game.movePlayer(Direction.LEFT);
            case D, RIGHT -> game.movePlayer(Direction.RIGHT);
            case SPACE -> game.placeBomb();
            case Q -> game.cycleBombType();
            case E -> game.detonateRemoteBombs();
            default -> { return; }
        }
        e.consume();
    }

    public void handleMenu() {
    }

    public void handleHowToPlay() {
        /* kembali ke menu via tombol Back / Esc */
    }

    public void handlePlaying() {
    }

    public void handlePaused() {
    }

    public void handleGameOver(GameState state) {
    }

    public void handleInput() {
    }
}
