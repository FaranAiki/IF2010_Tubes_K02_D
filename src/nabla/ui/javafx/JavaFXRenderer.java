package nabla.ui.javafx;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import nabla.ui.IRenderer;
import nabla.game.Game;
import nabla.type.GameState;
import nabla.util.Position;

public class JavaFXRenderer implements IRenderer {
    private final Game game;
    private volatile boolean running = false;
    private Stage stage;
    private Canvas canvas;
    private Scene scene;
    private javafx.animation.AnimationTimer timer;

    public JavaFXRenderer(Game game) {
        this.game = game;
    }

    @Override
    public void start() {
        if (running) return;
        running = true;
        Platform.startup(() -> {
            stage = new Stage();
            canvas = new Canvas(800, 600);
            StackPane root = new StackPane(canvas);
            scene = new Scene(root, 800, 600);
            JavaFXSceneHolder.setScene(scene);
            stage.setScene(scene);
            stage.setTitle("Nangor Blast");
            stage.show();
            timer = new javafx.animation.AnimationTimer() {
                @Override
                public void handle(long now) {
                    renderFrame();
                }
            };
            timer.start();
        });
    }

    // TODO change this
    private void renderFrame() {
        if (canvas == null) return;
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.setFill(Color.BLACK);
        g.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        GameState state = game.getGameState();
        g.setFill(Color.WHITE);
        g.fillText("State: " + state, 20, 20);
        // draw player position if available
        try {
            Position p = game.getPlayer().getPosition();
            g.setFill(Color.LIMEGREEN);
            g.fillOval(p.getCol() * 40, p.getRow() * 40, 30, 30);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void stop() {
        running = false;
        Platform.runLater(() -> {
            if (timer != null) timer.stop();
            if (stage != null) stage.close();
        });
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public Game getGame() {
        return game;
    }

    @Override
    public void renderMenu() {
    }

    @Override
    public void renderHowToPlay() {
    }

    @Override
    public void renderGame(Game game) {
    }

    @Override
    public void renderGameOver(GameState state) {
    }

    @Override
    public void renderGameOverOptions() {
    }

    @Override
    public void renderPaused() {
    }

    @Override
    public void renderInvalidChoice() {
    }

    @Override
    public void renderExitMessage() {
    }
}
