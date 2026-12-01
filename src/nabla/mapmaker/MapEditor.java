package nabla.mapmaker;

import nabla.exception.InvalidMapException;
import nabla.game.MapLoader;
import nabla.model.world.Map;
import nabla.type.PowerUpType;
import nabla.type.TileType;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Model Map Maker (B03): menyimpan grid map yang sedang disunting beserta aturan pengeditannya.
 * <p>
 * Kelas ini tidak membaca input dan tidak mencetak apa pun, sehingga bisa dipakai bersama
 * tampilan apa saja (CLI lewat {@link MapMakerCLI}, atau versi Swing nantinya).
 * Kesalahan input dilaporkan lewat {@link IllegalArgumentException} atau
 * {@link IllegalStateException} dengan pesan yang siap ditampilkan.
 * <p>
 * Aturan yang dijaga:
 * <ul>
 *   <li>Grid selalu berukuran {@value Map#REQUIRED_WIDTH} kolom x {@value Map#REQUIRED_HEIGHT} baris.</li>
 *   <li>Tile pinggir selalu '#' dan tidak bisa diubah.</li>
 *   <li>Hanya simbol legenda F07.2 (tile pada {@link TileType} dan Power-Up pada {@link PowerUpType})
 *       yang boleh dipasang.</li>
 *   <li>Map hanya bisa disimpan jika lolos {@link Map#validate()}.</li>
 * </ul>
 * Setiap perubahan menyimpan salinan grid sebelumnya ke stack sehingga bisa dibatalkan
 * dengan {@link #undo()}.
 * <p>
 * Nomor baris dan kolom pada method publik dimulai dari 1, sama seperti spesifikasi
 * dan pesan kesalahan {@link Map#validate()}.
 */
public class MapEditor {
    /** Direktori bawaan tempat map buatan pemain disimpan, relatif terhadap direktori kerja. */
    public static final Path DEFAULT_MAPS_DIR = Path.of("config", "maps");
    /** Ekstensi file map. */
    public static final String EXTENSION = ".conf";

    /* Simbol untuk pinggir map dan isi awal map baru */
    private static final char BORDER = TileType.INDESTRUCTIBLE.tileToChar();
    private static final char FLOOR = TileType.WALKABLE.tileToChar();

    /* Nama map hanya huruf, angka, '-', '_' (juga mencegah path seperti "../x") */
    private static final Pattern NAME_PATTERN = Pattern.compile("[A-Za-z0-9_-]+");

    private final int width = Map.REQUIRED_WIDTH;
    private final int height = Map.REQUIRED_HEIGHT;
    private final Path mapsDir;

    /* Grid yang sedang disunting, [baris][kolom] mulai dari 0; null jika belum ada map */
    private char[][] grid;
    /* Nama map saat ini (dari load atau save terakhir); null jika map baru */
    private String name;
    /* Salinan grid sebelum tiap perubahan; puncak stack adalah keadaan sebelum perubahan terakhir */
    private final Deque<char[][]> history = new ArrayDeque<>();

    /** Buat editor yang menyimpan dan memuat map dari {@link #DEFAULT_MAPS_DIR}. */
    public MapEditor() {
        this(DEFAULT_MAPS_DIR);
    }

    /**
     * Buat editor dengan direktori map tertentu (misalnya untuk pengujian).
     *
     * @param mapsDir direktori tempat file map disimpan dan dimuat
     */
    public MapEditor(Path mapsDir) {
        this.mapsDir = mapsDir;
    }

    /**
     * Mulai map baru: pinggir diisi '#', bagian dalam diisi '.'.
     * Riwayat undo dikosongkan.
     */
    public void newMap() {
        grid = new char[height][width];
        for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) {
                grid[row][col] = isBorder(row, col) ? BORDER : FLOOR;
            }
        }
        name = null;
        history.clear();
    }

    /**
     * Muat map dari {@code <mapsDir>/<nama>.conf} lewat {@link MapLoader#loadFromFile(Path)}.
     * Riwayat undo dikosongkan.
     *
     * @param mapName nama file tanpa ekstensi
     * @throws IllegalArgumentException jika nama tidak sesuai aturan
     * @throws InvalidMapException jika file tidak ada, tidak bisa dibaca, atau map tidak valid;
     *         grid yang sedang disunting tidak berubah
     */
    public void load(String mapName) {
        checkName(mapName);
        Map map = MapLoader.loadFromFile(fileOf(mapName));

        /* Ukuran sudah dijamin 14x10 oleh validate(), tinggal salin simbolnya */
        String[] lines = map.getLayout().trim().split("\n");
        char[][] loaded = new char[height][];
        for (int row = 0; row < height; row++) {
            loaded[row] = lines[row].replaceAll("\\s+", "").toCharArray();
        }

        grid = loaded;
        name = map.getName();
        history.clear();
    }

    /**
     * Pasang simbol di satu tile. Keadaan sebelumnya disimpan untuk {@link #undo()}.
     *
     * @param row    nomor baris, mulai dari 1
     * @param col    nomor kolom, mulai dari 1
     * @param symbol simbol legenda F07.2
     * @return {@code true} jika grid berubah, {@code false} jika tile sudah berisi simbol itu
     * @throws IllegalStateException    jika belum ada map
     * @throws IllegalArgumentException jika posisi di luar map, posisi di pinggir,
     *                                  atau simbol tidak ada di legenda
     */
    public boolean set(int row, int col, char symbol) {
        requireMap();
        if (row < 1 || row > height || col < 1 || col > width) {
            throw new IllegalArgumentException("Posisi di luar map: baris harus 1-" + height
                    + ", kolom harus 1-" + width);
        }
        int r = row - 1;
        int c = col - 1;
        if (isBorder(r, c)) {
            throw new IllegalArgumentException("Tile pinggir (baris " + row + " kolom " + col
                    + ") selalu '" + BORDER + "' dan tidak bisa diubah");
        }
        if (!isLegendSymbol(symbol)) {
            throw new IllegalArgumentException("Simbol '" + symbol + "' tidak ada di legenda. "
                    + "Simbol yang boleh: " + legendSymbols());
        }
        if (grid[r][c] == symbol) {
            return false;
        }
        history.push(copyGrid());
        grid[r][c] = symbol;
        return true;
    }

    /**
     * Batalkan perubahan terakhir.
     *
     * @return {@code true} jika ada perubahan yang dibatalkan, {@code false} jika riwayat kosong
     */
    public boolean undo() {
        if (history.isEmpty()) {
            return false;
        }
        grid = history.pop();
        return true;
    }

    /**
     * Validasi grid saat ini dengan {@link Map#fromLayout(String, String)} dan {@link Map#validate()}.
     *
     * @return seluruh kesalahan dari {@link InvalidMapException#getErrors()};
     *         daftar kosong berarti map valid
     * @throws IllegalStateException jika belum ada map
     */
    public List<String> validate() {
        requireMap();
        try {
            Map map = Map.fromLayout(name == null ? "Tanpa Nama" : name, toLayout());
            map.validate();
            return Collections.emptyList();
        } catch (InvalidMapException e) {
            return e.getErrors();
        }
    }

    /**
     * Simpan map ke {@code <mapsDir>/<nama>.conf} dengan format yang sama seperti
     * {@code config/map.conf}: baris pertama nama, lalu layout dengan simbol dipisah spasi.
     * File dengan nama yang sama akan ditimpa.
     *
     * @param mapName nama map, hanya huruf, angka, '-', '_'
     * @return lokasi file yang ditulis
     * @throws IllegalStateException    jika belum ada map
     * @throws IllegalArgumentException jika nama tidak sesuai aturan
     * @throws InvalidMapException      jika map belum valid (berisi seluruh kesalahan)
     * @throws IOException              jika file gagal ditulis
     */
    public Path save(String mapName) throws IOException {
        requireMap();
        checkName(mapName);
        List<String> errors = validate();
        if (!errors.isEmpty()) {
            throw new InvalidMapException(errors);
        }

        Files.createDirectories(mapsDir);
        Path file = fileOf(mapName);
        Files.writeString(file, mapName + "\n" + toLayout() + "\n");
        name = mapName;
        return file;
    }

    /**
     * Daftar nama map (tanpa ekstensi) di direktori map, urut abjad.
     *
     * @return daftar nama; kosong jika direktori belum ada
     * @throws IOException jika direktori gagal dibaca
     */
    public List<String> listMaps() throws IOException {
        List<String> names = new ArrayList<>();
        if (!Files.isDirectory(mapsDir)) {
            return names;
        }
        try (DirectoryStream<Path> files = Files.newDirectoryStream(mapsDir, "*" + EXTENSION)) {
            for (Path file : files) {
                String fileName = file.getFileName().toString();
                names.add(fileName.substring(0, fileName.length() - EXTENSION.length()));
            }
        }
        Collections.sort(names);
        return names;
    }

    /**
     * Layout grid saat ini: satu baris per baris map, simbol dipisah spasi,
     * baris dipisah {@code \n}.
     *
     * @throws IllegalStateException jika belum ada map
     */
    public String toLayout() {
        requireMap();
        StringBuilder sb = new StringBuilder();
        for (int row = 0; row < height; row++) {
            if (row > 0) sb.append('\n');
            for (int col = 0; col < width; col++) {
                if (col > 0) sb.append(' ');
                sb.append(grid[row][col]);
            }
        }
        return sb.toString();
    }

    /**
     * @param row nomor baris, mulai dari 1
     * @param col nomor kolom, mulai dari 1
     * @return simbol pada tile tersebut
     */
    public char getSymbol(int row, int col) {
        requireMap();
        return grid[row - 1][col - 1];
    }

    /** @return {@code true} jika sudah ada map yang disunting (setelah new atau load) */
    public boolean hasMap() { return grid != null; }

    /** @return nama map saat ini, atau {@code null} jika belum pernah disimpan atau dimuat */
    public String getName() { return name; }

    public int getWidth() { return width; }
    public int getHeight() { return height; }

    /** @return banyak perubahan yang masih bisa dibatalkan */
    public int getUndoCount() { return history.size(); }

    /** @return direktori tempat map disimpan dan dimuat */
    public Path getMapsDir() { return mapsDir; }

    /**
     * @return {@code true} jika simbol termasuk legenda F07.2 (tile atau Power-Up)
     */
    public static boolean isLegendSymbol(char symbol) {
        return TileType.charToTile(symbol) != null || PowerUpType.charToPowerUp(symbol) != null;
    }

    /** @return semua simbol legenda F07.2 dipisah spasi, tanpa duplikat */
    public static String legendSymbols() {
        StringBuilder sb = new StringBuilder();
        for (TileType type : TileType.values()) {
            char c = type.tileToChar();
            if (sb.indexOf(String.valueOf(c)) < 0) {
                sb.append(c).append(' ');
            }
        }
        for (PowerUpType type : PowerUpType.values()) {
            sb.append(type.powerUpToChar()).append(' ');
        }
        return sb.toString().trim();
    }

    /** @return {@code true} jika nama map hanya berisi huruf, angka, '-', '_' */
    public static boolean isValidName(String mapName) {
        return mapName != null && NAME_PATTERN.matcher(mapName).matches();
    }

    private void checkName(String mapName) {
        if (!isValidName(mapName)) {
            throw new IllegalArgumentException("Nama map \"" + mapName
                    + "\" tidak valid: hanya boleh huruf, angka, '-', dan '_'");
        }
    }

    private Path fileOf(String mapName) {
        return mapsDir.resolve(mapName + EXTENSION);
    }

    private boolean isBorder(int row, int col) {
        return row == 0 || row == height - 1 || col == 0 || col == width - 1;
    }

    private void requireMap() {
        if (grid == null) {
            throw new IllegalStateException("Belum ada map. Ketik 'new' atau 'load <nama>' dulu");
        }
    }

    private char[][] copyGrid() {
        char[][] copy = new char[height][];
        for (int row = 0; row < height; row++) {
            copy[row] = grid[row].clone();
        }
        return copy;
    }
}
