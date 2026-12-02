package nabla.ui.javafx;

import javafx.scene.image.Image;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Cache sprite dari folder asset/image.
 * <p>
 * Satu animasi = satu folder berisi file *_0.png, *_1.png, ... (preview/sheet diabaikan karena itu
 * hanya untuk visualisasi saja).
 * Gambar dimuat sekali lalu disimpan, jadi aman dipanggil tiap frame.
 */
public final class SpriteBank {
    private static final Path ROOT = Path.of("asset", "image");
    private static final Pattern FRAME = Pattern.compile(".*_(\\d+)\\.png");
    private static final Image[] NONE = new Image[0];

    private static final Map<String, Image[]> anims = new HashMap<>();
    private static final Map<String, Image> singles = new HashMap<>();

    private SpriteBank() {
    }

    /** Frame animasi dari folder, contoh "deeper/walk_down". */
    public static Image[] anim(String folder) {
        return anims.computeIfAbsent(folder, SpriteBank::loadFolder);
    }

    /** Satu gambar, contoh "tile/tile_ice.png". */
    public static Image image(String file) {
        return singles.computeIfAbsent(file, f -> {
            Path p = ROOT.resolve(f);
            return Files.exists(p) ? new Image(p.toUri().toString()) : null;
        });
    }

    /** Ambil frame ke-i (wrap-around), null kalau animasi tidak ada. */
    public static Image frame(String folder, int i) {
        Image[] a = anim(folder);
        if (a.length == 0) return null;
        return a[Math.floorMod(i, a.length)];
    }

    private static Image[] loadFolder(String folder) {
        Path dir = ROOT.resolve(folder);
        if (!Files.isDirectory(dir)) return NONE;
        Map<Integer, Image> byIndex = new HashMap<>();
        try (Stream<Path> files = Files.list(dir)) {
            files.forEach(p -> {
                Matcher m = FRAME.matcher(p.getFileName().toString());
                if (m.matches()) {
                    byIndex.put(Integer.parseInt(m.group(1)), new Image(p.toUri().toString()));
                }
            });
        } catch (IOException e) {
            return NONE;
        }
        Image[] out = new Image[byIndex.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = byIndex.get(i);
        }
        return out;
    }
}
