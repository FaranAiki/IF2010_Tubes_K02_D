package nabla.controller;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import nabla.game.Game;
import nabla.type.GameState;
import nabla.ui.javafx.JavaFXSceneHolder;
import nabla.util.Direction;

import java.util.EnumSet;
import java.util.Set;

public class JavaFXController extends AbstractController {
    private final Set<KeyCode> heldKeys = EnumSet.noneOf(KeyCode.class);
    private final Set<KeyCode> pressedActions = EnumSet.noneOf(KeyCode.class);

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
            Scene inputScene = scene;
            Platform.runLater(() -> {
                if (!running) return;
                inputScene.addEventFilter(KeyEvent.KEY_PRESSED, this::onKeyPressed);
                inputScene.addEventFilter(KeyEvent.KEY_RELEASED, this::onKeyReleased);
            });
        }
    }

    private void onKeyPressed(KeyEvent e) {
        KeyCode key = e.getCode();
        GameState state = getGameState();
        if (key == KeyCode.ESCAPE) {
            if (pressedActions.add(key)) {
                switch (state) {
                    case PLAYING -> setGameState(GameState.PAUSED);
                    case PAUSED -> setGameState(GameState.PLAYING);
                    case HOW_TO_PLAY, MAP_MAKER, OUTFIT -> setGameState(GameState.MENU);
                    default -> { }
                }
            }
            e.consume();
            return;
        }
        if (key == KeyCode.SPACE || key == KeyCode.Q || key == KeyCode.E) {
            // A tap can start and end between controller ticks, so dispatch on the press event.
            boolean firstPress = pressedActions.add(key);
            if (state == GameState.PLAYING) {
                if (firstPress) {
                    switch (key) {
                        case SPACE -> game.placeBomb();
                        case Q -> game.cycleBombType();
                        case E -> game.detonateRemoteBombs();
                        default -> { }
                    }
                }
                e.consume();
            }
            return;
        }
        synchronized (heldKeys) {
            heldKeys.add(key);
        }
        if (state == GameState.PLAYING) e.consume();
    }

    private void onKeyReleased(KeyEvent e) {
        KeyCode key = e.getCode();
        pressedActions.remove(key);
        synchronized (heldKeys) {
            heldKeys.remove(key);
        }
    }

    @Override
    public void handlePlaying() {
        KeyCode moveKey = null;
        synchronized (heldKeys) {
            if (heldKeys.contains(KeyCode.W) || heldKeys.contains(KeyCode.UP)) moveKey = KeyCode.W;
            if (heldKeys.contains(KeyCode.S) || heldKeys.contains(KeyCode.DOWN)) moveKey = KeyCode.S;
            if (heldKeys.contains(KeyCode.A) || heldKeys.contains(KeyCode.LEFT)) moveKey = KeyCode.A;
            if (heldKeys.contains(KeyCode.D) || heldKeys.contains(KeyCode.RIGHT)) moveKey = KeyCode.D;
        }
        if (moveKey != null) {
            Direction dir = switch (moveKey) {
                case W, UP -> Direction.UP;
                case S, DOWN -> Direction.DOWN;
                case A, LEFT -> Direction.LEFT;
                case D, RIGHT -> Direction.RIGHT;
                default -> null;
            };
            if (dir != null) game.movePlayer(dir);
        }
    }

    public void handleMenu() {
        clearHeld();
    }

    public void handleHowToPlay() {
        clearHeld();
    }

    public void handlePaused() {
        clearHeld();
    }

    public void handleGameOver(GameState state) {
        clearHeld();
    }

    public void handleInput() {
    }

    private void clearHeld() {
        synchronized (heldKeys) {
            heldKeys.clear();
        }
    }
}
