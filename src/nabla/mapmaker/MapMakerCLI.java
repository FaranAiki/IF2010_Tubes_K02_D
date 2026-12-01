package nabla.mapmaker;

import nabla.exception.InvalidMapException;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

/**
 * Tampilan Map Maker berbasis CLI (B03).
 * <p>
 * Membaca perintah baris demi baris dari {@link Scanner}, meneruskannya ke {@link MapEditor},
 * lalu mencetak hasilnya. Semua aturan edit ada di {@link MapEditor}; kelas ini hanya
 * mengurai perintah dan menampilkan pesan.
 * <p>
 * Perintah (nomor baris dan kolom mulai dari 1):
 * <pre>
 *   new                          map baru 14x10, pinggir '#', isi '.'
 *   load &lt;nama&gt;                  muat config/maps/&lt;nama&gt;.conf
 *   show                         tampilkan grid dengan nomor baris dan kolom
 *   set &lt;baris&gt; &lt;kolom&gt; &lt;simbol&gt;  pasang simbol legenda F07.2
 *   undo                         batalkan perubahan terakhir
 *   validate                     cek map dan tampilkan seluruh kesalahan
 *   save [nama]                  simpan jika valid (tanpa nama: pakai nama map saat ini)
 *   list                         daftar map di config/maps/
 *   help                         tampilkan bantuan
 *   exit                         keluar
 * </pre>
 */
public class MapMakerCLI {
    private static final String PROMPT = "mapmaker> ";

    private final MapEditor editor;
    private final Scanner in;
    private final PrintStream out;
    /* Cetak ulang perintah setelah prompt; berguna saat input dialirkan dari file */
    private final boolean echo;

    /**
     * @param editor model yang disunting
     * @param in     sumber perintah
     * @param out    tujuan keluaran
     * @param echo   {@code true} untuk mencetak ulang setiap perintah yang dibaca
     */
    public MapMakerCLI(MapEditor editor, Scanner in, PrintStream out, boolean echo) {
        this.editor = editor;
        this.in = in;
        this.out = out;
        this.echo = echo;
    }

    /**
     * Jalankan Map Maker sampai perintah {@code exit} atau input habis.
     */
    public void run() {
        out.println("=== Nangor Blast Map Maker ===");
        out.println("Ketik 'help' untuk daftar perintah.");

        while (true) {
            out.print(PROMPT);
            if (!in.hasNextLine()) {
                out.println();
                break;
            }
            String line = in.nextLine().trim();
            if (echo) {
                out.println(line);
            }
            if (line.isEmpty()) {
                continue;
            }
            if (!execute(line.split("\\s+"))) {
                break;
            }
        }
        out.println("Keluar dari Map Maker.");
    }

    /**
     * Jalankan satu perintah. Kesalahan input ditampilkan, tidak menghentikan Map Maker.
     *
     * @param args perintah beserta argumennya
     * @return {@code false} jika perintahnya {@code exit}
     */
    private boolean execute(String[] args) {
        String command = args[0].toLowerCase();
        try {
            switch (command) {
                case "new":      doNew(); break;
                case "load":     doLoad(args); break;
                case "show":     doShow(); break;
                case "set":      doSet(args); break;
                case "undo":     doUndo(); break;
                case "validate": doValidate(); break;
                case "save":     doSave(args); break;
                case "list":     doList(); break;
                case "help":     printHelp(); break;
                case "exit":     return false;
                default:
                    out.println("Perintah tidak dikenal: " + args[0] + ". Ketik 'help'.");
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            out.println("Gagal: " + e.getMessage());
        } catch (IOException e) {
            out.println("Gagal mengakses file: " + e.getMessage());
        }
        return true;
    }

    private void doNew() {
        editor.newMap();
        out.println("Map baru " + editor.getWidth() + "x" + editor.getHeight() + " dibuat.");
        doShow();
    }

    private void doLoad(String[] args) {
        requireArgs(args, 2, "load <nama>");
        try {
            editor.load(args[1]);
        } catch (InvalidMapException e) {
            out.println("Gagal memuat map:");
            printErrors(e.getErrors());
            return;
        }
        out.println("Map \"" + editor.getName() + "\" dimuat.");
        doShow();
    }

    private void doShow() {
        if (!editor.hasMap()) {
            throw new IllegalStateException("Belum ada map. Ketik 'new' atau 'load <nama>' dulu");
        }
        StringBuilder sb = new StringBuilder("    ");
        for (int col = 1; col <= editor.getWidth(); col++) {
            sb.append(String.format("%3d", col));
        }
        out.println(sb);
        for (int row = 1; row <= editor.getHeight(); row++) {
            sb.setLength(0);
            sb.append(String.format("%3d ", row));
            for (int col = 1; col <= editor.getWidth(); col++) {
                sb.append("  ").append(editor.getSymbol(row, col));
            }
            out.println(sb);
        }
    }

    private void doSet(String[] args) {
        requireArgs(args, 4, "set <baris> <kolom> <simbol>");
        int row = parseNumber(args[1], "baris");
        int col = parseNumber(args[2], "kolom");
        if (args[3].length() != 1) {
            throw new IllegalArgumentException("Simbol harus satu karakter, dapat \"" + args[3] + "\"");
        }
        char symbol = args[3].charAt(0);
        if (editor.set(row, col, symbol)) {
            out.println("Baris " + row + " kolom " + col + " = '" + symbol + "'");
        } else {
            out.println("Baris " + row + " kolom " + col + " sudah berisi '" + symbol + "', tidak ada perubahan.");
        }
    }

    private void doUndo() {
        if (!editor.hasMap()) {
            throw new IllegalStateException("Belum ada map. Ketik 'new' atau 'load <nama>' dulu");
        }
        if (editor.undo()) {
            out.println("Perubahan terakhir dibatalkan (sisa " + editor.getUndoCount() + ").");
            doShow();
        } else {
            out.println("Tidak ada perubahan yang bisa dibatalkan.");
        }
    }

    private void doValidate() {
        List<String> errors = editor.validate();
        if (errors.isEmpty()) {
            out.println("Map valid.");
        } else {
            out.println("Map tidak valid (" + errors.size() + " kesalahan):");
            printErrors(errors);
        }
    }

    private void doSave(String[] args) throws IOException {
        String mapName;
        if (args.length >= 2) {
            mapName = args[1];
        } else if (editor.getName() != null) {
            mapName = editor.getName();
        } else {
            throw new IllegalArgumentException("Format: save <nama>");
        }
        try {
            Path file = editor.save(mapName);
            out.println("Map disimpan ke " + file);
        } catch (InvalidMapException e) {
            out.println("Map belum valid, tidak disimpan (" + e.getErrors().size() + " kesalahan):");
            printErrors(e.getErrors());
        }
    }

    private void doList() throws IOException {
        List<String> names = editor.listMaps();
        if (names.isEmpty()) {
            out.println("Belum ada map di " + editor.getMapsDir());
            return;
        }
        out.println("Map di " + editor.getMapsDir() + ":");
        for (String name : names) {
            out.println("  " + name);
        }
    }

    private void printHelp() {
        out.println("Perintah (baris dan kolom mulai dari 1):");
        out.println("  new                           map baru 14x10, pinggir '#', isi '.'");
        out.println("  load <nama>                   muat map dari " + editor.getMapsDir());
        out.println("  show                          tampilkan grid");
        out.println("  set <baris> <kolom> <simbol>  pasang simbol (pinggir tidak bisa diubah)");
        out.println("  undo                          batalkan perubahan terakhir");
        out.println("  validate                      cek map sesuai F00.3");
        out.println("  save [nama]                   simpan jika valid; nama: huruf, angka, '-', '_'");
        out.println("  list                          daftar map tersimpan");
        out.println("  help                          tampilkan bantuan ini");
        out.println("  exit                          keluar");
        out.println("Simbol: " + MapEditor.legendSymbols());
        out.println("  # tembok  D block  R reinforced  P player  E enemy  B boss  X exit");
        out.println("  W air  H lava  I es  L laser  S saklar  G/g gerbang tutup/buka");
        out.println("  + bomb up  f fire up  s speed up  r remote detonator  h heart");
    }

    private static void requireArgs(String[] args, int count, String usage) {
        if (args.length != count) {
            throw new IllegalArgumentException("Format: " + usage);
        }
    }

    private static int parseNumber(String text, String label) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Nomor " + label + " harus angka, dapat \"" + text + "\"");
        }
    }

    private void printErrors(List<String> errors) {
        for (String error : errors) {
            out.println("  - " + error);
        }
    }

    /**
     * Titik masuk sementara agar Map Maker bisa dicoba langsung:
     * {@code java -cp bin nabla.mapmaker.MapMakerCLI [--echo]}.
     * Opsi {@code --echo} mencetak ulang setiap perintah, berguna saat input dari file.
     */
    public static void main(String[] args) {
        boolean echo = args.length > 0 && args[0].equals("--echo");
        new MapMakerCLI(new MapEditor(), new Scanner(System.in), System.out, echo).run();
    }
}
