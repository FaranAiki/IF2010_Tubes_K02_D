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
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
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
import javafx.scene.text.TextAlignment;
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
import nabla.ui.IRenderer;
import nabla.util.Position;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Renderer JavaFX.
 * <p>
 * Menggunakan AnimationTimer untuk rendering frame-by-frame.
 * UI screens (Menu, HowToPlay, MapMaker, Pause, GameOver) dibangun sekali
 * di start() dan ditampilkan/tersembunyi via showScreen().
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
    private Node outfitPane;
    private Node pausePane;
    private VBox gameOverPane;
    private Label gameOverTitle;
    private GameState lastState;
    private Canvas menuStrip;
    private Canvas outfitPreview;
    private final PlayerOutfit outfit = new PlayerOutfit();
    private final GameView gameView = new GameView(JavaFXRenderer::pixel, outfit);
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
            outfitPane = buildOutfit();
            pausePane = buildPause();
            gameOverPane = buildGameOver();

            StackPane root = new StackPane(canvas, menuPane, howToPane, mapMakerPane, outfitPane, pausePane, gameOverPane);
            root.setStyle(BG);
            Scene scene = new Scene(root, WIDTH, HEIGHT);
            JavaFXSceneHolder.setScene(scene);

            stage.setScene(scene);
            stage.setTitle("Nangor Blast");
            stage.setResizable(false);
            stage.setOnCloseRequest(e -> exitApp());
            stage.sizeToScene();
            stage.centerOnScreen();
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
        } else if (state == GameState.OUTFIT) {
            drawOutfitPreview(t);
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
        outfit.draw(g, "walk_right", (int) (t * 10), x + s * 1.4, 0, s);
    }

    private void showScreen(GameState state) {
        menuPane.setVisible(state == GameState.MENU);
        howToPane.setVisible(state == GameState.HOW_TO_PLAY);
        mapMakerPane.setVisible(state == GameState.MAP_MAKER);
        outfitPane.setVisible(state == GameState.OUTFIT);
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

    private Node buildMenu() {
        Label title = new Label("NANGOR BLAST");
        title.setFont(pixel(44));
        title.setTextFill(Color.web(C_ACCENT));
        title.setStyle(HARD_SHADOW);

        menuStrip = new Canvas(560, 64);

        Button play = menuButton("Play", "btnPlay");
        play.setOnAction(e -> { playSelectSound(); startDefaultGame(); });
        Button how = menuButton("How to Play", "btnHowToPlay");
        how.setOnAction(e -> { playSelectSound(); game.setGameState(GameState.HOW_TO_PLAY); });
        Button chooseOutfit = menuButton("Outfit", "btnOutfit");
        chooseOutfit.setOnAction(e -> { playSelectSound(); game.setGameState(GameState.OUTFIT); });
        Button maker = menuButton("Map Maker", "btnMapMaker");
        maker.setOnAction(e -> { playSelectSound(); game.setGameState(GameState.MAP_MAKER); });
        Button exit = menuButton("Exit", "btnExit");
        exit.setOnAction(e -> { playSelectSound(); exitApp(); });

        Label credit = new Label("K02-D  IF2010");
        credit.setFont(pixel(8));
        credit.setTextFill(Color.web("#d8e3ef"));
        credit.setStyle(HARD_SHADOW);

        VBox box = new VBox(14, title, menuStrip, spacer(12), play, how, chooseOutfit, maker, exit, spacer(24), credit);
        box.setAlignment(Pos.CENTER);
        SceneBackdrop.apply(box, "main_menu");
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

        GridPane keys = new GridPane();
        keys.setHgap(6);
        keys.setVgap(5);
        keys.add(guideKey("W", 36, true), 1, 0);
        keys.addRow(1, guideKey("A", 36, false), guideKey("S", 36, false), guideKey("D", 36, false));

        HBox primary = guideRow(
                guideCard("MOVE", 280, 136, keys, guideSprite("deeper/walk_up", 54)),
                guideCard("DROP BOMB", 280, 136, guideKey("SPACE", 130, false),
                        guideSprite("bomb/normal_bomb", 38)));

        HBox actions = guideRow(
                guideCard("SWITCH BOMB", 183, 92, guideKey("Q", 36, false),
                        guideSprite("bomb/normal_bomb", 24), guideArrow(),
                        guideSprite("bomb/pumped_bomb", 24)),
                guideCard("DETONATE", 183, 92, guideKey("E", 36, true),
                        guideSprite("bomb/remote_bomb", 24), guideArrow(),
                        guideSprite("effect/explosion_center", 28)),
                guideCard("PAUSE", 183, 92, guideKey("ESC", 76, false)));

        HBox rules = guideRow(
                guideRule("LOOT", "tile/tile_destructible.png", "powerup/powerup_fire_up"),
                guideRule("STEEL", "bomb/pumped_bomb", "tile/tile_reinforced.png"),
                guideRule("-1 LIFE", "enemy/normal/enemy_patrol", "powerup/powerup_heart"),
                guideRule("BOSS", "bomb/remote_bomb", "enemy/boss/boss_mantis/idle"),
                guideRule("EXIT", "deeper/walk_down", "tile/tile_exit.png"));

        Label tip = new Label("REMOTE DETONATOR BY SPAWN  /  HIT MANTIS WHEN VULNERABLE");
        tip.setFont(pixel(8));
        tip.setTextFill(Color.web(C_FG));
        tip.setPadding(new Insets(8));
        tip.setStyle("-fx-background-color: rgba(15,15,27,0.87);");

        Button back = menuButton("Back", "btnHowToBack");
        back.setOnAction(e -> { playSelectSound(); game.setGameState(GameState.MENU); });
        VBox box = new VBox(11, title, primary, actions, rules, tip, back);
        box.setPadding(new Insets(12));
        box.setAlignment(Pos.CENTER);
        VBox.setMargin(title, new Insets(0, 0, 19, 0));
        SceneBackdrop.apply(box, "green_garden");
        box.setVisible(false);
        return box;
    }

    private static HBox guideRow(Node... items) {
        HBox row = new HBox(10, items);
        row.setAlignment(Pos.CENTER);
        return row;
    }

    private static VBox guideCard(String caption, double width, double height, Node... items) {
        Label label = new Label(caption);
        label.setFont(pixel(9));
        label.setTextFill(Color.web(C_ACCENT));
        VBox card = new VBox(8, guideRow(items), label);
        card.setAlignment(Pos.CENTER);
        card.setPrefSize(width, height);
        card.setStyle("-fx-background-color: rgba(15,15,27,0.88);"
                + "-fx-border-color: #f4f4f4; -fx-border-width: 2;");
        return card;
    }

    private static VBox guideRule(String caption, String before, String after) {
        return guideCard(caption, 106, 66, guideSprite(before, 26),
                guideArrow(), guideSprite(after, 26));
    }

    private static Label guideArrow() {
        Label arrow = new Label(">");
        arrow.setFont(pixel(9));
        arrow.setTextFill(Color.web(C_FG));
        return arrow;
    }

    private static Label guideKey(String key, double width, boolean highlighted) {
        Label label = new Label(key);
        label.setAlignment(Pos.CENTER);
        label.setPrefSize(width, 32);
        label.setFont(pixel(10));
        label.setTextFill(Color.web(C_BG));
        label.setStyle("-fx-background-color: " + (highlighted ? C_ACCENT : C_FG) + ";"
                + "-fx-border-color: transparent transparent #78839b transparent;"
                + "-fx-border-width: 0 0 4 0;");
        return label;
    }

    private static ImageView guideSprite(String file, double size) {
        Image image = file.endsWith(".png") ? SpriteBank.image(file) : SpriteBank.frame(file, 0);
        ImageView icon = new ImageView(image);
        icon.setFitWidth(size);
        icon.setFitHeight(size);
        icon.setSmooth(false);
        return icon;
    }

    private Node buildOutfit() {
        Label title = heading("Outfit");
        outfitPreview = new Canvas(360, 184);
        outfitPreview.setId("outfitPreview");

        CheckBox goggles = new CheckBox("GOGGLES");
        goggles.setId("outfit-goggles");
        goggles.setFont(pixel(8));
        goggles.setTextFill(Color.web(C_FG));
        goggles.selectedProperty().addListener((obs, previous, selected) -> outfit.setGoggles(selected));

        ComboBox<PlayerOutfit.Character> character = new ComboBox<>();
        character.setId("outfitCharacter");
        character.getItems().setAll(PlayerOutfit.Character.values());
        character.getSelectionModel().select(PlayerOutfit.Character.DIPPER);
        Label characterLabel = whiteLabel("CHARACTER");
        characterLabel.setLabelFor(character);

        HBox gogglesRow = guideRow(goggles);
        gogglesRow.setMinHeight(22);
        character.valueProperty().addListener((obs, previous, selected) -> {
            if (selected == null) return;
            outfit.setCharacter(selected);
            goggles.setVisible(selected.supportsGoggles());
            goggles.setDisable(!selected.supportsGoggles());
        });

        VBox panel = new VBox(14, outfitPreview, guideRow(characterLabel, character), gogglesRow);
        panel.setAlignment(Pos.CENTER);
        panel.setPadding(new Insets(18));
        panel.setMaxWidth(430);
        panel.setStyle("-fx-background-color: rgba(15,15,27,0.93);"
                + "-fx-border-color: #d8e3ef; -fx-border-width: 2;");

        Button back = menuButton("Back", "btnOutfitBack");
        back.setOnAction(e -> { playSelectSound(); game.setGameState(GameState.MENU); });
        VBox box = new VBox(18, title, panel, back);
        box.setAlignment(Pos.CENTER);
        SceneBackdrop.apply(box, "main_menu");
        return box;
    }

    private void drawOutfitPreview(double time) {
        GraphicsContext g = outfitPreview.getGraphicsContext2D();
        g.setImageSmoothing(false);
        g.clearRect(0, 0, 360, 184);
        g.setFill(Color.web("#26334a"));
        g.fillRect(8, 6, 166, 170);
        g.fillRect(186, 6, 166, 170);
        outfit.draw(g, "idle_down", (int) (time * 4), 27, 16, 128);
        outfit.draw(g, "walk_right", (int) (time * 8), 205, 16, 128);
        g.setFill(Color.web(C_ACCENT));
        g.setFont(pixel(8));
        g.setTextAlign(TextAlignment.CENTER);
        g.fillText("FRONT", 91, 162);
        g.fillText("WALK", 269, 162);
    }

    private Node buildPause() {
        Label title = heading("Paused");
        Button resume = menuButton("Resume", "btnResume");
        resume.setOnAction(e -> { playSelectSound(); game.setGameState(GameState.PLAYING); });
        Button menu = menuButton("Main Menu", "btnPauseMenu");
        menu.setOnAction(e -> { playSelectSound(); game.setGameState(GameState.MENU); });
        VBox box = new VBox(18, title, resume, menu);
        box.setAlignment(Pos.CENTER);
        box.setStyle("-fx-background-color: rgba(15,15,27,0.85);");
        box.setVisible(false);
        return box;
    }

    private VBox buildGameOver() {
        gameOverTitle = heading("GAME OVER");
        Button retry = menuButton("Play Again", "btnRetry");
        retry.setOnAction(e -> { playSelectSound(); game.restart(); });
        Button menu = menuButton("Main Menu", "btnGameOverMenu");
        menu.setOnAction(e -> { playSelectSound(); game.setGameState(GameState.MENU); });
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

    private void playSelectSound() {
        nabla.game.GameEventListener l = game.getEventListener();
        if (l != null) l.onSound(nabla.ui.SoundEvent.MENU_SELECT);
    }

    private void exitApp() {
        running = false;
        if (timer != null) timer.stop();
        Platform.exit();
        System.exit(0);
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
}
