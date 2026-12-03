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
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import nabla.game.Game;
import nabla.game.MapLoader;
import nabla.model.CharacterLook;
import nabla.model.CharacterLook.Equipment;
import nabla.model.CharacterLook.Outfit;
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
import java.util.EnumMap;
import java.util.StringJoiner;

/**
 * Renderer JavaFX.
 * <p>
 * Menggunakan AnimationTimer untuk rendering frame-by-frame.
 * UI screens (Menu, HowToPlay, Character, MapMaker, Pause, GameOver) dibangun sekali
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
    private Node pausePane;
    private VBox gameOverPane;
    private Label gameOverTitle;
    private GameState lastState;
    private Canvas menuStrip;
    private final GameView gameView = new GameView(JavaFXRenderer::pixel);
    private MapEditorView mapEditor;

    /* layar custom character */
    private static final double PREVIEW_SIZE = 192; /* sprite 48x48 diperbesar 4x */
    private static final double PREVIEW_FPS = 4;
    private Node characterPane;
    private Canvas characterPreview;
    private Label characterSummary;
    private final EnumMap<Outfit, Button> outfitButtons = new EnumMap<>(Outfit.class);
    private final EnumMap<Equipment, Button> equipmentButtons = new EnumMap<>(Equipment.class);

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
            characterPane = buildCharacter();
            mapMakerPane = mapEditor.getPane();
            pausePane = buildPause();
            gameOverPane = buildGameOver();

            StackPane root = new StackPane(canvas, menuPane, howToPane, characterPane, mapMakerPane,
                    pausePane, gameOverPane);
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
        }
        if (state == GameState.CHARACTER) {
            drawCharacterPreview(t);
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
        characterPane.setVisible(state == GameState.CHARACTER);
        if (state == GameState.CHARACTER) refreshCharacterScreen();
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

    private Node buildMenu() {
        Label title = new Label("NANGOR BLAST");
        title.setFont(pixel(44));
        title.setTextFill(Color.web(C_ACCENT));
        title.setStyle(HARD_SHADOW);

        menuStrip = new Canvas(560, 64);

        Button play = menuButton("Play", "btnPlay");
        play.setOnAction(e -> { playSelectSound(); startDefaultGame(); });
        Button character = menuButton("Character", "btnCharacter");
        character.setOnAction(e -> { playSelectSound(); game.setGameState(GameState.CHARACTER); });
        Button how = menuButton("How to Play", "btnHowToPlay");
        how.setOnAction(e -> { playSelectSound(); game.setGameState(GameState.HOW_TO_PLAY); });
        Button maker = menuButton("Map Maker", "btnMapMaker");
        maker.setOnAction(e -> { playSelectSound(); game.setGameState(GameState.MAP_MAKER); });
        Button exit = menuButton("Exit", "btnExit");
        exit.setOnAction(e -> { playSelectSound(); exitApp(); });

        Label credit = new Label("K02-D  IF2010");
        credit.setFont(pixel(8));
        credit.setTextFill(Color.web(C_DIM));

        VBox box = new VBox(14, title, menuStrip, spacer(12), play, character, how, maker, exit, spacer(24), credit);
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
        back.setOnAction(e -> { playSelectSound(); game.setGameState(GameState.MENU); });

        VBox box = new VBox(20, title, rows, back);
        box.setAlignment(Pos.CENTER);
        box.setStyle(BG);
        box.setVisible(false);
        return box;
    }

    /**
     * Layar custom character: preview besar (animasi idle_down), 4 pilihan rompi,
     * 3 toggle perlengkapan, dan tombol Back. Pilihan langsung disimpan ke
     * {@link CharacterLook} milik Game dan terlihat di preview frame berikutnya.
     */
    private Node buildCharacter() {
        Label title = heading("Character");
        CharacterLook look = game.getCharacterLook();

        characterPreview = new Canvas(PREVIEW_SIZE, PREVIEW_SIZE);
        StackPane previewFrame = new StackPane(characterPreview);
        previewFrame.setPadding(new Insets(12));
        previewFrame.setStyle("-fx-border-color: " + C_FG + "; -fx-border-width: 4;");
        previewFrame.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        characterSummary = new Label();
        characterSummary.setFont(pixel(10));
        characterSummary.setTextFill(Color.web(C_ACCENT));

        HBox outfits = new HBox(12);
        outfits.setAlignment(Pos.CENTER);
        for (Outfit outfit : Outfit.values()) {
            Button b = choiceButton(outfit.getDisplayName(),
                    spriteIcon(SpriteBank.frame(outfit.getFolder() + "/idle_down", 0)), 170);
            b.setOnAction(e -> {
                playSelectSound();
                look.setOutfit(outfit);
                refreshCharacterScreen();
            });
            outfitButtons.put(outfit, b);
            outfits.getChildren().add(b);
        }

        HBox equipment = new HBox(12);
        equipment.setAlignment(Pos.CENTER);
        for (Equipment item : Equipment.values()) {
            Button b = choiceButton(item.getDisplayName(), spriteIcon(SpriteBank.image(item.getIcon())), 230);
            b.setOnAction(e -> {
                playSelectSound();
                look.toggle(item);
                refreshCharacterScreen();
            });
            equipmentButtons.put(item, b);
            equipment.getChildren().add(b);
        }

        Button back = menuButton("Back", "btnCharacterBack");
        back.setOnAction(e -> { playSelectSound(); game.setGameState(GameState.MENU); });

        VBox box = new VBox(14, title, previewFrame, characterSummary,
                sectionLabel("Vest"), outfits, sectionLabel("Equipment"), equipment, spacer(4), back);
        box.setAlignment(Pos.CENTER);
        box.setStyle(BG);
        box.setVisible(false);
        refreshCharacterScreen();
        return box;
    }

    /* animasi idle_down dengan rompi + perlengkapan terpilih, dibaca ulang tiap frame */
    private void drawCharacterPreview(double t) {
        GraphicsContext g = characterPreview.getGraphicsContext2D();
        g.setImageSmoothing(false);
        g.clearRect(0, 0, PREVIEW_SIZE, PREVIEW_SIZE);
        GameView.drawCharacter(g, game.getCharacterLook().copy(), "idle_down", (int) (t * PREVIEW_FPS),
                0, 0, PREVIEW_SIZE, 0, 0);
    }

    /* tandai rompi terpilih dan perlengkapan yang dipakai, perbarui teks ringkasan */
    private void refreshCharacterScreen() {
        CharacterLook look = game.getCharacterLook().copy();
        for (java.util.Map.Entry<Outfit, Button> e : outfitButtons.entrySet()) {
            setChoiceSelected(e.getValue(), look.getOutfit() == e.getKey());
        }
        for (java.util.Map.Entry<Equipment, Button> e : equipmentButtons.entrySet()) {
            boolean wearing = look.isWearing(e.getKey());
            e.getValue().setText((wearing ? "[X] " : "[ ] ") + e.getKey().getDisplayName().toUpperCase());
            setChoiceSelected(e.getValue(), wearing);
        }
        StringJoiner summary = new StringJoiner(" + ");
        summary.add(look.getOutfit().getDisplayName().toUpperCase());
        for (Equipment item : look.getEquipment()) {
            summary.add(item.getDisplayName().toUpperCase());
        }
        characterSummary.setText(summary.toString());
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

    /**
     * Tombol pilihan bergaya menuButton (border tebal, bayangan keras) dengan ikon.
     * Status terpilih disimpan di properties tombol; terpilih = border dan teks C_ACCENT,
     * hover = latar C_ACCENT seperti menuButton.
     */
    private static Button choiceButton(String text, Node icon, double width) {
        Button b = new Button(text.toUpperCase(), icon);
        b.setPrefWidth(width);
        b.setPrefHeight(52);
        b.setFont(pixel(10));
        b.setGraphicTextGap(10);
        b.setFocusTraversable(false);
        b.getProperties().put("selected", Boolean.FALSE);
        b.hoverProperty().addListener((obs, was, now) -> restyleChoice(b));
        b.setOnMousePressed(e -> { b.setTranslateX(4); b.setTranslateY(4); });
        b.setOnMouseReleased(e -> { b.setTranslateX(0); b.setTranslateY(0); });
        restyleChoice(b);
        return b;
    }

    private static void setChoiceSelected(Button b, boolean selected) {
        b.getProperties().put("selected", selected);
        restyleChoice(b);
    }

    private static void restyleChoice(Button b) {
        boolean selected = Boolean.TRUE.equals(b.getProperties().get("selected"));
        boolean hover = b.isHover();
        String fg = hover ? C_BG : (selected ? C_ACCENT : C_FG);
        String bg = hover ? C_ACCENT : C_BG;
        String border = hover || selected ? C_ACCENT : C_FG;
        b.setStyle("-fx-text-fill: " + fg + "; -fx-background-color: " + bg + "; -fx-background-radius: 0;"
                + "-fx-border-color: " + border + "; -fx-border-width: 4; -fx-padding: 4 10 4 10;"
                + "-fx-cursor: hand;" + HARD_SHADOW);
    }

    /* ikon 32x32 tanpa smoothing supaya piksel tetap tajam */
    private static ImageView spriteIcon(Image img) {
        ImageView iv = new ImageView(img);
        iv.setFitWidth(32);
        iv.setFitHeight(32);
        iv.setSmooth(false);
        return iv;
    }

    private static Label sectionLabel(String text) {
        Label l = new Label(text.toUpperCase());
        l.setFont(pixel(12));
        l.setTextFill(Color.web(C_FG));
        return l;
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
