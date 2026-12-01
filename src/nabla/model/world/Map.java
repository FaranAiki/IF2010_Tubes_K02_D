package nabla.model.world;

import nabla.exception.InvalidMapException;
import nabla.model.block.Block;
import nabla.model.block.BlockFactory;
import nabla.model.powerup.PowerUp;
import nabla.model.powerup.PowerUpFactory;
import nabla.type.BlockType;
import nabla.type.PowerUpType;
import nabla.type.TileType;
import nabla.util.Position;
import nabla.util.Size;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.Set;

/**
 * Map representasi area permainan berbentuk grid (F07).
 * <p>
 * <ul>
 *   <li><b>Prinsip Composition over Inheritance</b> Map <i>memiliki</i> {@link Size}
 *       untuk dimensi, bukan static final agar bisa mudah diubah meskipun tidak harus.</li>
 *   <li><b>Prinsip Factory Method</b> Buat map dari string layout melalui
 *       {@link #fromLayout(String, String)}.</li>
 *   <li><b>Prinsip Template Method</b> {@link #validate()} adalah template yang
 *       diimplementasikan oleh subclass (map type).</li>
 * </ul>
 */
public class Map {
    /** Lebar map yang diwajibkan F00.3 (kolom). */
    public static final int REQUIRED_WIDTH = 14;
    /** Tinggi map yang diwajibkan F00.3 (baris). */
    public static final int REQUIRED_HEIGHT = 10;
    /** Jumlah spawn Player yang diwajibkan. */
    public static final int REQUIRED_PLAYER_SPAWNS = 1;
    /** Jumlah spawn Normal Enemy yang diwajibkan. */
    public static final int REQUIRED_ENEMY_SPAWNS = 5;
    /** Jumlah spawn Boss yang diwajibkan. */
    public static final int REQUIRED_BOSS_SPAWNS = 1;
    /** Jumlah pintu keluar yang diwajibkan. */
    public static final int REQUIRED_EXITS = 1;

    /* Arah gerak BFS: atas, bawah, kiri, kanan (selisih baris, selisih kolom) */
    private static final int[][] DIRECTIONS = { {-1, 0}, {1, 0}, {0, -1}, {0, 1} };

    /* Map tidak bisa berubah-ubah sehingga digunakan final */
    private final Size size;

    /*
     * Nama dan layout asli, disimpan agar map bisa dibangun ulang dari awal (F00.4).
     * null jika Map dibuat lewat konstruktor, bukan fromLayout.
     */
    private String name;
    private String layout;

    /* Sumber acak isi Power-Up block, dipakai lagi oleh freshCopy(). null jika tidak dari layout */
    private Random random;

    /* Array asli dari tiles */
    private TileType[][] tiles;

    /* Daftar block entity yang ada di map */
    private final List<Block> blocks = new ArrayList<>();
    private Position playerSpawn;
    private final List<Position> enemySpawns = new ArrayList<>();
    private Position bossSpawn;
    private Position exit;

    /*
     * Power-Up awal dari layout (F07.2): posisi -> jenis.
     * Ditulis lengkap java.util.Map karena nama Map bentrok dengan kelas ini.
     * LinkedHashMap agar urutan sesuai urutan baca layout dan lookup per posisi O(1).
     */
    private final java.util.Map<Position, PowerUpType> initialPowerUps = new LinkedHashMap<>();

    public Map(int width, int height) {
        this.size = new Size(width, height);
        this.tiles = new TileType[height][width];
    }

    public Map(Size size) {
        this.size = size;
        this.tiles = new TileType[size.getHeight()][size.getWidth()];
    }

    /**
     * Buat Map dari string layout dengan sumber acak baru ({@code new Random()}).
     * Lihat {@link #fromLayout(String, String, Random)}.
     *
     * @throws InvalidMapException jika panjang baris tidak sama atau ada simbol yang tidak dikenal
     */
    public static Map fromLayout(String name, String layout) {
        return fromLayout(name, layout, new Random());
    }

    /**
     * Buat Map dari string layout (F07.2 Legenda).
     * Design Pattern Factory Method
     * Digunakan untuk mengubah suatu String menjadi objek Map
     * TODO: make sure ini digunakan untuk mengubah config
     * <p>
     * Simbol Power-Up ('+', 'f', 's', 'r', 'h') menjadi tile {@link TileType#WALKABLE}
     * dan posisinya disimpan di {@link #getInitialPowerUps()}.
     * <p>
     * Setiap Destructible Block diisi Power-Up acak (lihat {@link PowerUpFactory#randomDrop}),
     * lalu dipastikan ada minimal satu Remote Detonator (F06.3.9).
     *
     * @param random sumber acak untuk isi block; berikan seed tetap agar hasilnya bisa diulang
     *               (misalnya untuk pengujian). Disimpan dan dipakai lagi oleh {@link #freshCopy()}.
     * @throws InvalidMapException jika panjang baris tidak sama atau ada simbol yang
     *         tidak dikenal (pesan berisi nomor baris, kolom, dan simbolnya, mulai dari 1)
     */
    public static Map fromLayout(String name, String layout, Random random) {
        /* Konversi jadi array 1D dengan tiap entri string */
        String[] lines = layout.trim().split("\n");
        int height = lines.length;

        /* Hitung lebar dari baris pertama dengan menghilangkan spacebar/space lainnya */
        String firstLine = lines[0].replaceAll("\\s+", "");
        int width = firstLine.length();

        Map map = new Map(width, height);
        map.tiles = new TileType[height][width];
        map.name = name;
        map.layout = layout;
        map.random = random;

        for (int row = 0; row < height; row++) {
            String line = lines[row].replaceAll("\\s+", "");

            if (line.length() != width) {
                throw new InvalidMapException(name + ": baris " + (row + 1) + " harus " + width + " kolom");
            }

            for (int col = 0; col < width; col++) {
                char c = line.charAt(col);
                Position pos = new Position(row, col);

                /* Power-Up dicek dulu: tile-nya bisa dilalui, jenisnya disimpan terpisah */
                PowerUpType powerUp = PowerUpType.charToPowerUp(c);
                if (powerUp != null) {
                    map.tiles[row][col] = TileType.WALKABLE;
                    map.initialPowerUps.put(pos, powerUp);
                    continue;
                }

                TileType tile = TileType.charToTile(c);
                if (tile == null) {
                    throw new InvalidMapException(name + ": simbol tidak dikenal '" + c
                            + "' di baris " + (row + 1) + ", kolom " + (col + 1));
                }
                map.tiles[row][col] = tile;
                separate(c, pos, map, tile);
            }
        }

        map.fillPowerUps(random);

        /* Player dan enemy dibuat oleh Game, bukan Map */
        return map;
    }

    /**
     * Isi Power-Up ke Destructible Block (F04.2.2.3, F06.3).
     * <p>
     * Setiap Destructible Block diundi dengan {@link PowerUpFactory#randomDrop}. Jika setelah itu
     * belum ada satu pun Remote Detonator (baik dari simbol 'r' maupun isi block), satu
     * Destructible Block yang bisa dijangkau Player dipilih acak dan isinya diganti
     * Remote Detonator (F06.3.9). Jika tidak ada block yang memenuhi, map dibiarkan apa adanya.
     */
    private void fillPowerUps(Random random) {
        for (Block block : blocks) {
            if (block.getType() == BlockType.DESTRUCTIBLE) {
                block.setContainedPowerUp(PowerUpFactory.randomDrop(random, block.getPosition()));
            }
        }

        if (hasRemoteDetonator() || playerSpawn == null) {
            /* playerSpawn null berarti layout tidak valid, validate() yang akan melaporkannya */
            return;
        }

        Set<Position> reachable = reachableFrom(playerSpawn);
        List<Block> candidates = new ArrayList<>();
        for (Block block : blocks) {
            if (block.getType() == BlockType.DESTRUCTIBLE && reachable.contains(block.getPosition())) {
                candidates.add(block);
            }
        }
        if (!candidates.isEmpty()) {
            Block chosen = candidates.get(random.nextInt(candidates.size()));
            chosen.setContainedPowerUp(
                    PowerUpFactory.create(PowerUpType.REMOTE_DETONATOR, chosen.getPosition()));
        }
    }

    /** @return true jika ada Remote Detonator dari simbol layout atau di dalam block */
    private boolean hasRemoteDetonator() {
        if (initialPowerUps.containsValue(PowerUpType.REMOTE_DETONATOR)) {
            return true;
        }
        for (Block block : blocks) {
            PowerUp inside = block.getContainedPowerUp();
            if (inside != null && inside.getType() == PowerUpType.REMOTE_DETONATOR) {
                return true;
            }
        }
        return false;
    }

    private static void separate(char c, Position pos, Map map, TileType tile) {
        switch (tile) {
            case INDESTRUCTIBLE:
                map.blocks.add(BlockFactory.create(BlockType.INDESTRUCTIBLE, pos));
                break;
            case DESTRUCTIBLE:
                map.blocks.add(BlockFactory.create(BlockType.DESTRUCTIBLE, pos));
                break;
            case REINFORCED:
                map.blocks.add(BlockFactory.create(BlockType.REINFORCED, pos));
                break;
            case SPAWN_PLAYER:
                map.playerSpawn = pos;
                break;
            case SPAWN_ENEMY:
                map.enemySpawns.add(pos);
                break;
            case SPAWN_BOSS:
                map.bossSpawn = pos;
                break;
            case EXIT:
                map.exit = pos;
                break;
            default:
                break;
        }
    }

    /**
     * Validasi map sesuai F00.3. Subclass boleh meng-override untuk aturan tambahan.
     * <p>
     * Aturan yang dicek:
     * <ol>
     *   <li>Ukuran tepat {@value #REQUIRED_WIDTH} kolom x {@value #REQUIRED_HEIGHT} baris.</li>
     *   <li>Tepat {@value #REQUIRED_PLAYER_SPAWNS} spawn Player, {@value #REQUIRED_ENEMY_SPAWNS}
     *       spawn Normal Enemy, {@value #REQUIRED_BOSS_SPAWNS} spawn Boss, dan
     *       {@value #REQUIRED_EXITS} Exit. Dihitung langsung dari grid tile sehingga simbol
     *       yang dobel tetap terdeteksi.</li>
     *   <li>Semua titik spawn dan Exit berada di tile yang bisa dilalui dan tidak saling menempati.</li>
     *   <li>Ada jalur dari Player ke Boss dan dari Player ke Exit (dicek dengan BFS,
     *       lihat {@code reachableFrom}).</li>
     *   <li>Ada minimal satu Remote Detonator (F06.3.9), dari simbol 'r' atau di dalam
     *       Destructible Block. Saat dibuat dari layout, block yang bisa dijangkau Player
     *       sudah diisi otomatis, jadi aturan ini hanya gagal jika layout tidak punya 'r'
     *       dan tidak ada Destructible Block yang bisa dijangkau Player.</li>
     * </ol>
     * Semua kesalahan dikumpulkan dulu, lalu dilempar sekaligus.
     *
     * @throws InvalidMapException jika ada minimal satu aturan yang dilanggar;
     *         {@link InvalidMapException#getErrors()} berisi seluruh kesalahan
     */
    public void validate() {
        List<String> errors = new ArrayList<>();

        /* 1. Ukuran */
        if (getWidth() != REQUIRED_WIDTH) {
            errors.add("Lebar map harus " + REQUIRED_WIDTH + " kolom, dapat " + getWidth());
        }
        if (getHeight() != REQUIRED_HEIGHT) {
            errors.add("Tinggi map harus " + REQUIRED_HEIGHT + " baris, dapat " + getHeight());
        }

        /* 2. Jumlah spawn & exit, dihitung ulang dari grid (field bisa tertimpa saat parsing) */
        List<Position> players = findTiles(TileType.SPAWN_PLAYER);
        List<Position> enemies = findTiles(TileType.SPAWN_ENEMY);
        List<Position> bosses = findTiles(TileType.SPAWN_BOSS);
        List<Position> exits = findTiles(TileType.EXIT);

        checkCount(errors, "spawn Player", players, REQUIRED_PLAYER_SPAWNS);
        checkCount(errors, "spawn Normal Enemy", enemies, REQUIRED_ENEMY_SPAWNS);
        checkCount(errors, "spawn Boss", bosses, REQUIRED_BOSS_SPAWNS);
        checkCount(errors, "Exit", exits, REQUIRED_EXITS);

        /* 3. Spawn harus di tile yang bisa dilalui dan tidak bertumpuk */
        List<Position> allSpawns = new ArrayList<>();
        allSpawns.addAll(players);
        allSpawns.addAll(enemies);
        allSpawns.addAll(bosses);
        allSpawns.addAll(exits);

        Set<Position> occupied = new HashSet<>();
        for (Position pos : allSpawns) {
            if (!occupied.add(pos)) {
                errors.add("Lebih dari satu titik spawn di " + describe(pos));
            }
            if (!isPassable(tiles[pos.getRow()][pos.getCol()])) {
                errors.add("Titik spawn di " + describe(pos) + " tidak bisa dilalui");
            }
        }

        /* 4. Jalur, hanya bisa dicek jika titik awalnya jelas (tepat satu Player) */
        if (players.size() == REQUIRED_PLAYER_SPAWNS) {
            Set<Position> reachable = reachableFrom(players.get(0));
            if (bosses.size() == REQUIRED_BOSS_SPAWNS && !reachable.contains(bosses.get(0))) {
                errors.add("Tidak ada jalur dari Player " + describe(players.get(0))
                        + " ke Boss " + describe(bosses.get(0)));
            }
            if (exits.size() == REQUIRED_EXITS && !reachable.contains(exits.get(0))) {
                errors.add("Tidak ada jalur dari Player " + describe(players.get(0))
                        + " ke Exit " + describe(exits.get(0)));
            }
        }

        /* 5. Remote Detonator (F06.3.9) */
        if (!hasRemoteDetonator()) {
            errors.add("Harus ada minimal satu Remote Detonator: tambahkan simbol '"
                    + PowerUpType.REMOTE_DETONATOR.powerUpToChar()
                    + "' atau Destructible Block yang bisa dijangkau Player");
        }

        if (!errors.isEmpty()) {
            throw new InvalidMapException(errors);
        }
    }

    /**
     * Cari semua tile yang bisa dicapai dari {@code start} (Breadth-First Search).
     * <p>
     * Mulai dari {@code start}, periksa tetangga atas/bawah/kiri/kanan. Tetangga yang
     * masih di dalam map, bisa dilalui, dan belum pernah dikunjungi dimasukkan ke antrean.
     * Diulang sampai antrean kosong.
     *
     * @param start posisi awal (biasanya spawn Player)
     * @return himpunan semua posisi yang bisa dicapai, termasuk {@code start}
     */
    private Set<Position> reachableFrom(Position start) {
        Set<Position> visited = new HashSet<>();
        Queue<Position> queue = new ArrayDeque<>();

        visited.add(start);
        queue.add(start);

        while (!queue.isEmpty()) {
            Position current = queue.poll();
            for (int[] dir : DIRECTIONS) {
                int row = current.getRow() + dir[0];
                int col = current.getCol() + dir[1];
                if (!isInside(row, col) || !isPassable(tiles[row][col])) {
                    continue;
                }
                /* Position baru, bukan current.move(), karena Position mutable */
                Position next = new Position(row, col);
                if (visited.add(next)) {
                    queue.add(next);
                }
            }
        }
        return visited;
    }

    /**
     * Tile yang bisa dilalui untuk keperluan validasi jalur. Hanya tembok
     * {@link TileType#INDESTRUCTIBLE} ('#') yang menghalangi; block 'D' dan 'R'
     * dianggap bisa dilalui karena bisa dihancurkan, tile lingkungan lain juga
     * dianggap bisa dilalui (misalnya Gate bisa dibuka lewat Switch).
     */
    private static boolean isPassable(TileType tile) {
        return tile != null && tile != TileType.INDESTRUCTIBLE;
    }

    private boolean isInside(int row, int col) {
        return row >= 0 && row < getHeight() && col >= 0 && col < getWidth();
    }

    /** Kumpulkan posisi semua tile berjenis {@code type}, urut baris lalu kolom. */
    private List<Position> findTiles(TileType type) {
        List<Position> result = new ArrayList<>();
        for (int row = 0; row < getHeight(); row++) {
            for (int col = 0; col < getWidth(); col++) {
                if (tiles[row][col] == type) {
                    result.add(new Position(row, col));
                }
            }
        }
        return result;
    }

    private static void checkCount(List<String> errors, String label, List<Position> found, int required) {
        if (found.size() == required) {
            return;
        }
        StringBuilder sb = new StringBuilder("Harus ada tepat " + required + " " + label
                + ", dapat " + found.size());
        if (!found.isEmpty()) {
            sb.append(" (");
            for (int i = 0; i < found.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(describe(found.get(i)));
            }
            sb.append(")");
        }
        errors.add(sb.toString());
    }

    /** Posisi dalam format yang dibaca manusia, nomor mulai dari 1 (sama seperti fromLayout). */
    private static String describe(Position pos) {
        return "baris " + (pos.getRow() + 1) + " kolom " + (pos.getCol() + 1);
    }

    /**
     * Buat Map baru dari layout asli, seperti saat pertama kali dimuat (F00.4).
     * <p>
     * Dipakai saat restart: block yang sudah dihancurkan (dihapus dari {@link #getBlocks()})
     * muncul kembali, tile yang berubah dikembalikan, dan objek Map lama tidak disentuh.
     * Validasi tidak diulang karena layout yang sama sudah lolos parsing sebelumnya.
     * <p>
     * Isi Power-Up di block diundi ulang memakai sumber acak yang sama dengan Map ini,
     * sehingga isinya bisa berbeda dari sebelumnya, tetapi tetap ada minimal satu
     * Remote Detonator.
     *
     * @return Map baru yang tidak berbagi state dengan Map ini
     * @throws IllegalStateException jika Map ini tidak dibuat lewat {@link #fromLayout(String, String)}
     */
    public Map freshCopy() {
        if (layout == null) {
            throw new IllegalStateException("Map tidak punya layout asli, tidak bisa dibuat ulang");
        }
        return fromLayout(name, layout, random);
    }

    /**
     * Ubah Power-Up awal dari simbol layout ({@link #getInitialPowerUps()}) menjadi objek
     * {@link PowerUp} lewat {@link PowerUpFactory}.
     * <p>
     * Setiap pemanggilan membuat objek baru, jadi aman dipanggil lagi saat restart.
     *
     * @return daftar Power-Up baru yang aktif, urut sesuai pembacaan layout
     */
    public List<PowerUp> createInitialPowerUps() {
        List<PowerUp> result = new ArrayList<>();
        for (java.util.Map.Entry<Position, PowerUpType> entry : initialPowerUps.entrySet()) {
            result.add(PowerUpFactory.create(entry.getValue(), entry.getKey()));
        }
        return result;
    }

    /** @return nama map (baris pertama file map), atau {@code null} jika tidak dibuat dari layout */
    public String getName() { return name; }

    /** @return layout asli map, atau {@code null} jika tidak dibuat dari layout */
    public String getLayout() { return layout; }

    public Size getSize() { return size; }

    public int getWidth() { return size.getWidth(); }
    public int getHeight() { return size.getHeight(); }

    public TileType[][] getTiles() { return tiles; }
    public List<Block> getBlocks() { return blocks; }

    public Block getBlockAt(Position pos) {
        for (Block block : blocks) {
            if (block.isActive() && block.getPosition().isSameTile(pos)) {
                return block;
            }
        }
        return null;
    }

    public void removeBlock(Block block) {
        if (block != null) {
            block.deactivate();
            blocks.remove(block);
        }
    }

    public Position getPlayerSpawn() { return playerSpawn; }
    public List<Position> getEnemySpawns() { return enemySpawns; }

    public Position getBossSpawn() { return bossSpawn; }
    public Position getExit() { return exit; }

    /**
     * Power-Up awal yang tertulis di layout, urut sesuai pembacaan layout.
     *
     * @return view read-only, posisi -> jenis Power-Up
     */
    public java.util.Map<Position, PowerUpType> getInitialPowerUps() {
        return Collections.unmodifiableMap(initialPowerUps);
    }

    /**
     * @return jenis Power-Up awal di posisi tersebut, atau {@code null} jika tidak ada
     */
    public PowerUpType getInitialPowerUpAt(Position pos) {
        return initialPowerUps.get(pos);
    }
}
