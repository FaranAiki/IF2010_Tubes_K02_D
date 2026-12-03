package nabla.controller;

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
    private final Set<KeyCode> consumedPress = EnumSet.noneOf(KeyCode.class);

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
            scene.addEventFilter(KeyEvent.KEY_RELEASED, this::onKeyReleased);
        }
    }

    private void onKeyPressed(KeyEvent e) {
        KeyCode k = e.getCode();
        if (k == null) return;
        GameState state = getGameState();
        if (k == KeyCode.ESCAPE) {
            if (!consumedPress.contains(k)) {
                switch (state) {
                    case PLAYING -> setGameState(GameState.PAUSED);
                    case PAUSED -> setGameState(GameState.PLAYING);
                    case HOW_TO_PLAY, MAP_MAKER, CHARACTER -> setGameState(GameState.MENU);
                    default -> { }
                }
                consumedPress.add(k);
            }
            e.consume();
            return;
        }
        synchronized (heldKeys) {
            heldKeys.add(k);
        }
        if (state == GameState.PLAYING) {
            e.consume();
        }
    }

    private void onKeyReleased(KeyEvent e) {
        KeyCode k = e.getCode();
        if (k == null) return;
        synchronized (heldKeys) {
            heldKeys.remove(k);
            consumedPress.remove(k);
        }
    }

    @Override
    public void handlePlaying() {
        KeyCode moveKey = null;
        boolean space;
        boolean q;
        boolean eKey;
        synchronized (heldKeys) {
            /* prioritas arah terakhir yang masih ditahan: cek urutan WASD/arrow yang umum */
            if (heldKeys.contains(KeyCode.W) || heldKeys.contains(KeyCode.UP)) moveKey = KeyCode.W;
            if (heldKeys.contains(KeyCode.S) || heldKeys.contains(KeyCode.DOWN)) moveKey = KeyCode.S;
            if (heldKeys.contains(KeyCode.A) || heldKeys.contains(KeyCode.LEFT)) moveKey = KeyCode.A;
            if (heldKeys.contains(KeyCode.D) || heldKeys.contains(KeyCode.RIGHT)) moveKey = KeyCode.D;
            space = heldKeys.contains(KeyCode.SPACE) && !consumedPress.contains(KeyCode.SPACE);
            q = heldKeys.contains(KeyCode.Q) && !consumedPress.contains(KeyCode.Q);
            eKey = heldKeys.contains(KeyCode.E) && !consumedPress.contains(KeyCode.E);
            if (space) consumedPress.add(KeyCode.SPACE);
            if (q) consumedPress.add(KeyCode.Q);
            if (eKey) consumedPress.add(KeyCode.E);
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
        if (space) game.placeBomb();
        if (q) game.cycleBombType();
        if (eKey) game.detonateRemoteBombs();
    }

    public void handleMenu() {
        clearHeld();
    }

    public void handleHowToPlay() {
        clearHeld();
    }

    /** Layar karakter dikendalikan tombol mouse, jadi tombol keyboard yang ditahan dibuang. */
    public void handleCharacter() {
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
            consumedPress.clear();
        }
    }
}
