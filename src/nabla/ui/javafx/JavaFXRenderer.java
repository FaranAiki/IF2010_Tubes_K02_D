package nabla.ui.javafx;

import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import nabla.game.Game;
import nabla.game.MapLoader;
import nabla.model.bomb.Bomb;
import nabla.model.bomb.Explosion;
import nabla.model.block.Block;
import nabla.model.enemy.NormalEnemy;
import nabla.model.world.Map;
import nabla.singleton.Config;
import nabla.type.GameState;
import nabla.type.TileType;
import nabla.ui.IRenderer;
import nabla.util.Position;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Renderer JavaFX.
 * <p>
 * Setiap frame (AnimationTimer) renderer membaca {@link GameState} dari {@link Game}
 * lalu menampilkan layar yang sesuai: Main Menu, Playing, Paused, How To Play,
 * Map Maker, dan Game Over. Tombol pada menu hanya mengubah state Game.
 */
public class JavaFXRenderer implements IRenderer {
    private static final double WIDTH = 960;
    private static final double HEIGHT = 680;
    private static final String C_BG = "#0f0f1b";
    private static final String C_FG = "#f4f4f4";
    private static final String C_ACCENT = "#ffcd75";
    private static final String C_DIM = "#566c86";
    private static final String BG = "-fx-background-color: " + C_BG + ";";
    private static final String HARD_SHADOW = "-fx-effect: dropshadow(one-pass-box, #000000, 0, 1, 4, 4);";
    private static final String FONT_PATH = "asset/font/PressStart2P-Regular.ttf";
    private static String pixelFamily;

    private final Game game;
    private final MapLoader mapLoader = new MapLoader();
    private volatile boolean running = false;

    private Stage stage;
    private Canvas canvas;
    private AnimationTimer timer;

    private Node menuPane;
    private Node howToPane;
    private Node mapMakerPane;
    private Node pausePane;
    private VBox gameOverPane;
    private Label gameOverTitle;
    private GameState lastState;
    private Canvas menuStrip;
    private final GameView gameView = new GameView(JavaFXRenderer::pixel);
    private MapEditorView mapEditor;

    public JavaFXRenderer(Game game) {
        this.game = game;
    }

    @Override
    public void start() {
        if (running) return;
        running = true;
        Platform.startup(() -> {
            this.mapEditor = new MapEditorView(game);
            stage = new Stage();
            canvas = new Canvas(WIDTH, HEIGHT);

            menuPane = buildMenu();
            howToPane = buildHowToPlay();
            mapMakerPane = mapEditor.getPane();
            pausePane = buildPause();
            gameOverPane = buildGameOver();

            StackPane root = new StackPane(canvas, menuPane, howToPane, mapMakerPane, pausePane, gameOverPane);
            root.setStyle(BG);
            Scene scene = new Scene(root, WIDTH, HEIGHT);
            JavaFXSceneHolder.setScene(scene);

            stage.setScene(scene);
            stage.setTitle("Nangor Blast");
            stage.setOnCloseRequest(e -> exitApp());
            stage.show();

            timer = new AnimationTimer() {
                @Override
                public void handle(long now) {
                    renderFrame();
                }
            };
            timer.start();
        });
    }

    private void renderFrame() {
        double t = System.nanoTime() / 1e9;
        GameState state = game.getGameState();
        if (state != lastState) {
            showScreen(state);
            lastState = state;
        }
        if (state == GameState.MENU) {
            drawMenuStrip(t);
        }
        if (state == GameState.PLAYING || state == GameState.PAUSED
                || state == GameState.WIN || state == GameState.LOSE) {
            gameView.draw(canvas.getGraphicsContext2D(), game, WIDTH, HEIGHT, t);
        }
    }

    /* si Deeper lari di bawah judul, dikejar musuh */
    private void drawMenuStrip(double t) {
        GraphicsContext g = menuStrip.getGraphicsContext2D();
        double w = menuStrip.getWidth();
        g.setImageSmoothing(false);
        g.clearRect(0, 0, w, menuStrip.getHeight());
        double s = 64;
        double loop = w + s * 3;
        double x = (t * 110) % loop - s * 2;
        g.drawImage(SpriteBank.frame("enemy/normal/enemy_chase_aggro", (int) (t * 6)), x, 0, s, s);
        g.drawImage(SpriteBank.frame("deeper/walk_right", (int) (t * 10)), x + s * 1.4, 0, s, s);
    }

    private void showScreen(GameState state) {
        menuPane.setVisible(state == GameState.MENU);
        howToPane.setVisible(state == GameState.HOW_TO_PLAY);
        mapMakerPane.setVisible(state == GameState.MAP_MAKER);
        pausePane.setVisible(state == GameState.PAUSED);
        boolean over = state == GameState.WIN || state == GameState.LOSE;
        gameOverPane.setVisible(over);
        if (over) {
            gameOverTitle.setText(state == GameState.WIN ? "YOU WIN!" : "GAME OVER");
            gameOverTitle.setTextFill(state == GameState.WIN ? Color.web("#7CFFB2") : Color.web("#FF6B6B"));
        }
        canvas.setVisible(state == GameState.PLAYING || state == GameState.PAUSED || over);
        canvas.getParent().requestFocus();
    }

    /* ===================== screens ===================== */

    private Node buildMenu() {
        Label title = new Label("NANGOR BLAST");
        title.setFont(pixel(44));
        title.setTextFill(Color.web(C_ACCENT));
        title.setStyle(HARD_SHADOW);

        menuStrip = new Canvas(560, 64);

        Button play = menuButton("Play", "btnPlay");
        play.setOnAction(e -> startDefaultGame());
        Button how = menuButton("How to Play", "btnHowToPlay");
        how.setOnAction(e -> game.setGameState(GameState.HOW_TO_PLAY));
        Button maker = menuButton("Map Maker", "btnMapMaker");
        maker.setOnAction(e -> game.setGameState(GameState.MAP_MAKER));
        Button exit = menuButton("Exit", "btnExit");
        exit.setOnAction(e -> exitApp());

        Label credit = new Label("K02-D  IF2010");
        credit.setFont(pixel(8));
        credit.setTextFill(Color.web(C_DIM));

        VBox box = new VBox(14, title, menuStrip, spacer(12), play, how, maker, exit, spacer(24), credit);
        box.setAlignment(Pos.CENTER);
        box.setStyle(BG);
        return box;
    }

    private void startDefaultGame() {
        try {
            mapLoader.loadDefaultMap(game);
        } catch (RuntimeException ex) {
            System.err.println("Gagal memuat map: " + ex.getMessage());
        }
    }

    private Node buildHowToPlay() {
        Label title = heading("How to Play");

        GridPane rows = new GridPane();
        rows.setHgap(18);
        rows.setVgap(10);
        rows.setPadding(new Insets(20, 28, 20, 28));
        rows.setStyle("-fx-border-color: " + C_FG + "; -fx-border-width: 4;");
        rows.setMaxWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        String[][] items = {
                {"deeper/walk_down", "WASD", "move"},
                {"bomb/normal_bomb", "SPACE", "drop bomb"},
                {"bomb/pumped_bomb", "Q", "switch bomb"},
                {"bomb/remote_bomb", "E", "blow remote bombs"},
                {"tile/tile_destructible.png", "", "crates break"},
                {"tile/tile_reinforced.png", "", "steel needs pumped bomb"},
                {"enemy/normal/enemy_patrol", "", "touch = lose a heart"},
                {"powerup/powerup_fire_up", "", "grab items from crates"},
                {"tile/tile_exit.png", "", "clear enemies, walk in"},
        };
        for (int i = 0; i < items.length; i++) {
            String src = items[i][0];
            Image img = src.endsWith(".png") ? SpriteBank.image(src) : SpriteBank.frame(src, 0);
            ImageView iv = new ImageView(img);
            iv.setFitWidth(32);
            iv.setFitHeight(32);
            iv.setSmooth(false);
            Label key = new Label(items[i][1]);
            key.setFont(pixel(10));
            key.setTextFill(Color.web(C_ACCENT));
            key.setMinWidth(70);
            Label desc = new Label(items[i][2]);
            desc.setFont(pixel(10));
            desc.setTextFill(Color.web(C_FG));
            rows.addRow(i, iv, key, desc);
        }

        Button back = menuButton("Back", "btnHowToBack");
        back.setOnAction(e -> game.setGameState(GameState.MENU));

        VBox box = new VBox(20, title, rows, back);
        box.setAlignment(Pos.CENTER);
        box.setStyle(BG);
        box.setVisible(false);
        return box;
    }

    private Node buildPause() {
        Label title = heading("Paused");
        Button resume = menuButton("Resume", "btnResume");
        resume.setOnAction(e -> game.setGameState(GameState.PLAYING));
        Button menu = menuButton("Main Menu", "btnPauseMenu");
        menu.setOnAction(e -> game.setGameState(GameState.MENU));
        VBox box = new VBox(18, title, resume, menu);
        box.setAlignment(Pos.CENTER);
        box.setStyle("-fx-background-color: rgba(15,15,27,0.85);");
        box.setVisible(false);
        return box;
    }

    private VBox buildGameOver() {
        gameOverTitle = heading("GAME OVER");
        Button retry = menuButton("Play Again", "btnRetry");
        retry.setOnAction(e -> game.restart());
        Button menu = menuButton("Main Menu", "btnGameOverMenu");
        menu.setOnAction(e -> game.setGameState(GameState.MENU));
        VBox box = new VBox(18, gameOverTitle, retry, menu);
        box.setAlignment(Pos.CENTER);
        box.setStyle("-fx-background-color: rgba(15,15,27,0.85);");
        box.setVisible(false);
        return box;
    }

    @Override
    public void renderGame(Game game) {
        gameView.draw(canvas.getGraphicsContext2D(), game, WIDTH, HEIGHT, System.nanoTime() / 1e9);
    }

    private static Button menuButton(String text, String id) {
        Button b = new Button(text);
        b.setId(id);
        b.setText(text.toUpperCase());
        b.setPrefWidth(300);
        b.setPrefHeight(48);
        b.setFont(pixel(14));
        String base = "-fx-text-fill: " + C_FG + "; -fx-background-color: " + C_BG + "; -fx-background-radius: 0;"
                + "-fx-border-color: " + C_FG + "; -fx-border-width: 4; -fx-cursor: hand;" + HARD_SHADOW;
        String hover = "-fx-text-fill: " + C_BG + "; -fx-background-color: " + C_ACCENT + "; -fx-background-radius: 0;"
                + "-fx-border-color: " + C_ACCENT + "; -fx-border-width: 4; -fx-cursor: hand;" + HARD_SHADOW;
        b.setStyle(base);
        b.setOnMouseEntered(e -> b.setStyle(hover));
        b.setOnMouseExited(e -> b.setStyle(base));
        b.setOnMousePressed(e -> { b.setTranslateX(4); b.setTranslateY(4); });
        b.setOnMouseReleased(e -> { b.setTranslateX(0); b.setTranslateY(0); });
        b.setFocusTraversable(false);
        return b;
    }

    private static Button smallButton(String text) {
        Button b = new Button(text.toUpperCase());
        b.setPrefWidth(180);
        b.setFont(pixel(9));
        String base = "-fx-text-fill: " + C_FG + "; -fx-background-color: transparent; -fx-background-radius: 0;"
                + "-fx-border-color: " + C_FG + "; -fx-border-width: 2; -fx-padding: 8; -fx-cursor: hand;";
        String hover = "-fx-text-fill: " + C_BG + "; -fx-background-color: " + C_ACCENT + "; -fx-background-radius: 0;"
                + "-fx-border-color: " + C_ACCENT + "; -fx-border-width: 2; -fx-padding: 8; -fx-cursor: hand;";
        b.setStyle(base);
        b.setOnMouseEntered(e -> b.setStyle(hover));
        b.setOnMouseExited(e -> b.setStyle(base));
        b.setFocusTraversable(false);
        return b;
    }

    private static Label heading(String text) {
        Label l = new Label(text.toUpperCase());
        l.setFont(pixel(36));
        l.setTextFill(Color.web(C_ACCENT));
        l.setStyle(HARD_SHADOW);
        return l;
    }

    private static Label whiteLabel(String text) {
        Label l = new Label(text);
        l.setFont(pixel(8));
        l.setTextFill(Color.web(C_FG));
        return l;
    }

    /* Font pixel Press Start 2P (OFL), fallback ke Monospaced bold */
    private static Font pixel(double size) {
        if (pixelFamily == null) {
            Font f = null;
            try (var in = Files.newInputStream(Path.of(FONT_PATH))) {
                f = Font.loadFont(in, 12);
            } catch (Exception ignored) {
            }
            pixelFamily = f != null ? f.getFamily() : "";
        }
        return pixelFamily.isEmpty()
                ? Font.font("Monospaced", FontWeight.BOLD, size)
                : Font.font(pixelFamily, size);
    }

    private static Node spacer(double h) {
        Rectangle r = new Rectangle(1, h);
        r.setFill(Color.TRANSPARENT);
        return r;
    }

    private void exitApp() {
        running = false;
        if (timer != null) timer.stop();
        Platform.exit();
        System.exit(0);
    }

    /* ===================== IRenderer ===================== */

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

    /* Layar dibangun sekali di start() dan ditukar lewat showScreen(), jadi method ini no-op. */
    @Override
    public void renderMenu() {
    }

    @Override
    public void renderHowToPlay() {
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
