package nabla.controller;

import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import nabla.game.Game;
import nabla.type.GameState;
import nabla.ui.javafx.JavaFXSceneHolder;

public class JavaFXController extends AbstractController {
    public JavaFXController(Game game) {
        super(game);
    }

    @Override
    protected void onStart() {
        Scene scene = JavaFXSceneHolder.getScene();
        if (scene != null) {
            scene.setOnKeyPressed(this::onKeyPressed);
        }
    }

    private void onKeyPressed(KeyEvent e) {
        if (e.getCode() == KeyCode.ESCAPE) {
            setGameState(GameState.PAUSED);
        }
    }

    public void handleMenu() {
    }

    public void handleHowToPlay() {
        setGameState(GameState.MENU);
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
