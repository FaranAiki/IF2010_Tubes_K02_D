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
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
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
    /* palet 8-bit minimalis */
    private static final String C_BG = "#0f0f1b";
    private static final String C_FG = "#f4f4f4";
    private static final String C_ACCENT = "#ffcd75";
    private static final String C_DIM = "#566c86";
    private static final String BG = "-fx-background-color: " + C_BG + ";";
    private static final String HARD_SHADOW = "-fx-effect: dropshadow(one-pass-box, #000000, 0, 1, 4, 4);";
    private static final String FONT_PATH = "asset/font/PressStart2P-Regular.ttf";
    private static String pixelFamily;
    private static final String CUSTOM_MAP_FILE = "config/custom_map.conf";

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

    /* state map maker */
    private char[][] editorTiles;
    private GridPane editorGrid;
    private char brush = '#';
    private Label editorStatus;
    private Spinner<Integer> widthSpinner;
    private Spinner<Integer> heightSpinner;

    public JavaFXRenderer(Game game) {
        this.game = game;
    }

    @Override
    public void start() {
        if (running) return;
        running = true;
        Platform.startup(() -> {
            stage = new Stage();
            canvas = new Canvas(WIDTH, HEIGHT);

            menuPane = buildMenu();
            howToPane = buildHowToPlay();
            mapMakerPane = buildMapMaker();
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

    /* ===================== frame & state switching ===================== */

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

    /* ===================== map maker ===================== */

    private static final char[] PALETTE = {'.', '#', 'D', 'R', 'P', 'E', 'B', 'X', 'W', 'I', 'H', 'L', 'S', 'G'};

    private Node buildMapMaker() {
        Label title = heading("Map Maker");
        title.setFont(pixel(24));

        /* palette */
        FlowPane palette = new FlowPane(6, 6);
        palette.setPrefWrapLength(180);
        ToggleGroup group = new ToggleGroup();
        for (char c: PALETTE) {
            ToggleButton tb = new ToggleButton(c + " " + tileName(c).toUpperCase());
            tb.setToggleGroup(group);
            tb.setPrefWidth(170);
            tb.setAlignment(Pos.CENTER_LEFT);
            tb.setGraphic(editorIcon(c, 16));
            tb.setFont(pixel(8));
            String off = "-fx-background-color: transparent; -fx-background-radius: 0; -fx-text-fill: " + C_FG + ";"
                    + "-fx-border-color: " + C_DIM + "; -fx-border-width: 2; -fx-padding: 6;";
            String on = "-fx-background-color: " + C_FG + "; -fx-background-radius: 0; -fx-text-fill: " + C_BG + ";"
                    + "-fx-border-color: " + C_FG + "; -fx-border-width: 2; -fx-padding: 6;";
            tb.setStyle(off);
            tb.selectedProperty().addListener((o, was, now) -> tb.setStyle(now ? on : off));
            tb.setFocusTraversable(false);
            tb.setOnAction(e -> { brush = c; if (!tb.isSelected()) tb.setSelected(true); });
            if (c == brush) tb.setSelected(true);
            palette.getChildren().add(tb);
        }

        widthSpinner = new Spinner<>(5, 30, 14);
        heightSpinner = new Spinner<>(5, 20, 10);
        widthSpinner.setPrefWidth(80);
        heightSpinner.setPrefWidth(80);
        Button resize = smallButton("New");
        resize.setOnAction(e -> newEditorMap(widthSpinner.getValue(), heightSpinner.getValue()));
        HBox sizeRow = new HBox(6, whiteLabel("W"), widthSpinner, whiteLabel("H"), heightSpinner, resize);
        sizeRow.setAlignment(Pos.CENTER_LEFT);

        Button loadDefault = smallButton("Load Default");
        loadDefault.setOnAction(e -> loadEditorLayout(Config.defaultMapLayout));
        Button loadCustom = smallButton("Load Saved");
        loadCustom.setOnAction(e -> loadSavedMap());
        Button save = smallButton("Save");
        save.setOnAction(e -> saveEditorMap());
        Button playIt = smallButton("Play This Map");
        playIt.setOnAction(e -> playEditorMap());
        Button back = smallButton("Back");
        back.setOnAction(e -> game.setGameState(GameState.MENU));

        editorStatus = whiteLabel("Click or drag on the grid to paint.");
        editorStatus.setWrapText(true);
        editorStatus.setMaxWidth(180);

        VBox side = new VBox(10, palette, sizeRow, loadDefault, loadCustom, save, playIt, back, editorStatus);
        side.setPadding(new Insets(10));
        side.setPrefWidth(200);

        editorGrid = new GridPane();
        editorGrid.setHgap(0);
        editorGrid.setVgap(0);
        editorGrid.setAlignment(Pos.CENTER);
        ScrollPane scroll = new ScrollPane(editorGrid);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent;");

        if (Config.defaultMapLayout != null) {
            loadEditorLayout(Config.defaultMapLayout);
        } else {
            newEditorMap(14, 10);
        }

        BorderPane pane = new BorderPane();
        BorderPane.setAlignment(title, Pos.CENTER);
        BorderPane.setMargin(title, new Insets(12));
        pane.setTop(title);
        pane.setLeft(new ScrollPane(side) {{
            setFitToWidth(true);
            setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        }});
        pane.setCenter(scroll);
        pane.setStyle(BG);
        pane.setVisible(false);
        return pane;
    }

    private void newEditorMap(int w, int h) {
        editorTiles = new char[h][w];
        for (int r = 0; r < h; r++) {
            for (int c = 0; c < w; c++) {
                boolean border = r == 0 || c == 0 || r == h - 1 || c == w - 1;
                editorTiles[r][c] = border ? '#' : '.';
            }
        }
        rebuildEditorGrid();
    }

    private void loadEditorLayout(String layout) {
        if (layout == null || layout.isBlank()) {
            editorStatus.setText("No layout to load.");
            return;
        }
        String[] lines = layout.trim().split("\\R");
        int h = lines.length;
        int w = lines[0].replaceAll("\\s+", "").length();
        editorTiles = new char[h][w];
        for (int r = 0; r < h; r++) {
            String line = lines[r].replaceAll("\\s+", "");
            for (int c = 0; c < w; c++) {
                editorTiles[r][c] = c < line.length() ? line.charAt(c) : '.';
            }
        }
        widthSpinner.getValueFactory().setValue(w);
        heightSpinner.getValueFactory().setValue(h);
        rebuildEditorGrid();
    }

    private void rebuildEditorGrid() {
        editorGrid.getChildren().clear();
        int h = editorTiles.length;
        int w = editorTiles[0].length;
        double cell = Math.floor(Math.max(16, Math.min(48, Math.min(680.0 / w, 540.0 / h))) / 8) * 8;
        for (int r = 0; r < h; r++) {
            for (int c = 0; c < w; c++) {
                final int row = r, col = c;
                StackPane tile = new StackPane();
                tile.setPrefSize(cell, cell);
                ImageView floor = new ImageView(SpriteBank.image("tile/tile_walkable.png"));
                floor.setFitWidth(cell);
                floor.setFitHeight(cell);
                floor.setSmooth(false);
                ImageView top = editorIcon(editorTiles[r][c], cell);
                tile.getChildren().addAll(floor, top);
                tile.setOnMousePressed(e -> paint(row, col, top));
                tile.setOnDragDetected(e -> tile.startFullDrag());
                tile.setOnMouseDragEntered(e -> paint(row, col, top));
                editorGrid.add(tile, c, r);
            }
        }
    }

    private void paint(int r, int c, ImageView top) {
        /* spawn player, boss, exit hanya boleh satu */
        if (brush == 'P' || brush == 'B' || brush == 'X') {
            for (int i = 0; i < editorTiles.length; i++)
                for (int j = 0; j < editorTiles[i].length; j++)
                    if (editorTiles[i][j] == brush) editorTiles[i][j] = '.';
            editorTiles[r][c] = brush;
            rebuildEditorGrid();
            return;
        }
        editorTiles[r][c] = brush;
        top.setImage(editorImage(brush));
    }

    private static ImageView editorIcon(char c, double size) {
        ImageView iv = new ImageView(editorImage(c));
        iv.setFitWidth(size);
        iv.setFitHeight(size);
        iv.setSmooth(false);
        return iv;
    }

    /* sprite untuk tiap simbol peta (lantai digambar terpisah di bawahnya) */
    private static Image editorImage(char c) {
        return switch (c) {
            case '#' -> SpriteBank.image("tile/tile_indestructible.png");
            case 'D' -> SpriteBank.image("tile/tile_destructible.png");
            case 'R' -> SpriteBank.image("tile/tile_reinforced.png");
            case 'P' -> SpriteBank.frame("deeper/idle_down", 0);
            case 'E' -> SpriteBank.frame("enemy/normal/enemy_patrol", 0);
            case 'B' -> SpriteBank.frame("enemy/boss/boss_draco/idle", 0);
            case 'X' -> SpriteBank.image("tile/tile_exit.png");
            case 'W' -> SpriteBank.image("tile/tile_water.png");
            case 'I' -> SpriteBank.image("tile/tile_ice.png");
            case 'H' -> SpriteBank.image("tile/tile_lava_dormant.png");
            case 'L' -> SpriteBank.image("tile/tile_laser_active.png");
            case 'S' -> SpriteBank.image("tile/tile_switch.png");
            case 'G' -> SpriteBank.image("tile/tile_gate_closed.png");
            default -> SpriteBank.image("tile/tile_walkable.png");
        };
    }

    private String editorLayout() {
        StringBuilder sb = new StringBuilder();
        for (char[] row: editorTiles) {
            for (int c = 0; c < row.length; c++) {
                if (c > 0) sb.append(' ');
                sb.append(row[c]);
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    private void saveEditorMap() {
        try {
            Files.writeString(Path.of(CUSTOM_MAP_FILE), "Custom Map\n" + editorLayout());
            editorStatus.setText("Saved to " + CUSTOM_MAP_FILE);
        } catch (Exception ex) {
            editorStatus.setText("Save failed: " + ex.getMessage());
        }
    }

    private void loadSavedMap() {
        try {
            String raw = Files.readString(Path.of(CUSTOM_MAP_FILE)).trim();
            int nl = raw.indexOf('\n');
            loadEditorLayout(nl >= 0 ? raw.substring(nl + 1) : raw);
            editorStatus.setText("Loaded " + CUSTOM_MAP_FILE);
        } catch (Exception ex) {
            editorStatus.setText("No saved map found.");
        }
    }

    private void playEditorMap() {
        try {
            mapLoader.loadMap(game, "Custom Map", editorLayout());
            editorStatus.setText("Click or drag on the grid to paint.");
        } catch (RuntimeException ex) {
            editorStatus.setText("Invalid map: " + ex.getMessage());
        }
    }

    private void startDefaultGame() {
        try {
            mapLoader.loadDefaultMap(game);
        } catch (RuntimeException ex) {
            System.err.println("Gagal memuat map: " + ex.getMessage());
        }
    }

    /* ===================== playing ===================== */

    @Override
    public void renderGame(Game game) {
        gameView.draw(canvas.getGraphicsContext2D(), game, WIDTH, HEIGHT, System.nanoTime() / 1e9);
    }

    /* ===================== helpers ===================== */

    private static Color tileColor(char c) {
        return switch (c) {
            case '#' -> Color.web("#333c57");
            case 'D' -> Color.web("#a7704b");
            case 'R' -> Color.web("#94b0c2");
            case 'P' -> Color.web("#38b764");
            case 'E' -> Color.web("#b13e53");
            case 'B' -> Color.web("#5d275d");
            case 'X' -> Color.web("#ffcd75");
            case 'W' -> Color.web("#3b5dc9");
            case 'I' -> Color.web("#73eff7");
            case 'H' -> Color.web("#ef7d57");
            case 'L' -> Color.web("#e43b44");
            case 'S' -> Color.web("#a7f070");
            case 'G' -> Color.web("#566c86");
            case 'g' -> Color.web("#29366f");
            default -> Color.web("#1a1c2c");
        };
    }

    private static String tileName(char c) {
        return switch (c) {
            case '#' -> "Wall";
            case 'D' -> "Destructible";
            case 'R' -> "Reinforced";
            case 'P' -> "Player Spawn";
            case 'E' -> "Enemy Spawn";
            case 'B' -> "Boss Spawn";
            case 'X' -> "Exit";
            case 'W' -> "Water";
            case 'I' -> "Ice";
            case 'H' -> "Lava";
            case 'L' -> "Laser";
            case 'S' -> "Switch";
            case 'G' -> "Gate";
            default -> "Floor";
        };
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
