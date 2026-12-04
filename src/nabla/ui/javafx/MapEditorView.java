package nabla.ui.javafx;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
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
import nabla.game.Game;
import nabla.game.MapLoader;
import nabla.model.world.Map;
import nabla.singleton.Config;
import nabla.type.GameState;
import nabla.util.Position;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * View untuk Map Maker (B03) - editor peta terpisah dari renderer utama.
 * <p>
 * Mengelola UI palette, grid editor, dan aksi save/load/play.
 */
public class MapEditorView {
    private static final char[] PALETTE = {'.', '#', 'D', 'R', 'P', 'E', 'B', 'X', 'W', 'I', 'H', 'L', 'S', 'G'};
    private static final String CUSTOM_MAP_FILE = "config/custom_map.conf";

    private final Game game;
    private final MapLoader mapLoader = new MapLoader();

    private Node pane;
    private char[][] editorTiles;
    private GridPane editorGrid;
    private char brush = '#';
    private Label editorStatus;
    private Spinner<Integer> widthSpinner;
    private Spinner<Integer> heightSpinner;

    public MapEditorView(Game game) {
        this.game = game;
        this.pane = buildMapMaker();
    }

    public Node getPane() {
        return pane;
    }

    private Node buildMapMaker() {
        Label title = heading("Map Maker");
        title.setFont(pixel(24));

        /* palette */
        FlowPane palette = new FlowPane(6, 6);
        palette.setPrefWrapLength(180);
        ToggleGroup group = new ToggleGroup();
        for (char c : PALETTE) {
            ToggleButton tb = new ToggleButton(c + " " + tileName(c).toUpperCase());
            tb.setToggleGroup(group);
            tb.setPrefWidth(170);
            tb.setAlignment(Pos.CENTER_LEFT);
            tb.setGraphic(editorIcon(c, 16));
            tb.setFont(pixel(8));
            String off = "-fx-background-color: transparent; -fx-background-radius: 0; -fx-text-fill: #f4f4f4;"
                    + "-fx-border-color: #566c86; -fx-border-width: 2; -fx-padding: 6;";
            String on = "-fx-background-color: #f4f4f4; -fx-background-radius: 0; -fx-text-fill: #0f0f1b;"
                    + "-fx-border-color: #f4f4f4; -fx-border-width: 2; -fx-padding: 6;";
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
        side.setStyle("-fx-background-color: rgba(15,15,27,0.92);");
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
        SceneBackdrop.apply(pane, "white_glacier");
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
                tile.setStyle("-fx-background-color: #0f0f1b;");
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
            case 'B' -> SpriteBank.frame("enemy/boss/boss_mantis/idle", 0);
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
        for (char[] row : editorTiles) {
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

    /* shared style helpers (duplicate minimal set to avoid coupling) */
    private static final String C_BG = "#0f0f1b";
    private static final String C_FG = "#f4f4f4";
    private static final String C_ACCENT = "#ffcd75";
    private static final String C_DIM = "#566c86";
    private static final String HARD_SHADOW = "-fx-effect: dropshadow(one-pass-box, #000000, 0, 1, 4, 4);";
    private static final String FONT_PATH = "asset/font/PressStart2P-Regular.ttf";
    private static String pixelFamily;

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
}
