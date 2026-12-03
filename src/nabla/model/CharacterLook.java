package nabla.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Tampilan karakter pemain (custom character): rompi (outfit) dan perlengkapan yang dipakai.
 * <p>
 * Kelas ini hanya menyimpan pilihan pemain dan menerjemahkannya menjadi nama folder sprite
 * di bawah {@code asset/image/}. Tidak memengaruhi gameplay sama sekali dan tidak bergantung
 * pada JavaFX, jadi tetap berada di lapisan model.
 * <ul>
 *   <li><b>Encapsulation</b> Pilihan disimpan privat, diubah lewat method yang memvalidasi
 *       argumen; {@link #getEquipment()} mengembalikan salinan yang tidak bisa diubah.</li>
 *   <li><b>Concurrency</b> Semua method yang membaca/mengubah state {@code synchronized}, karena
 *       dibaca thread FX (renderer) dan bisa diubah dari handler tombol. Untuk menggambar satu
 *       frame, pakai {@link #copy()} supaya rompi dan perlengkapan konsisten satu sama lain.</li>
 * </ul>
 */
public class CharacterLook {

    /** Pilihan rompi; tiap rompi tahu folder sprite-nya relatif terhadap {@code asset/image/}. */
    public enum Outfit {
        DEEPER("Deeper", "deeper"),
        FOREST("Forest", "outfit/forest"),
        PLUM("Plum", "outfit/plum"),
        WINTER("Winter", "outfit/winter");

        private final String displayName;
        private final String folder;

        Outfit(String displayName, String folder) {
            this.displayName = displayName;
            this.folder = folder;
        }

        /** @return nama yang ditampilkan di layar karakter */
        public String getDisplayName() { return displayName; }

        /** @return folder sprite rompi ini, misalnya {@code "outfit/forest"} */
        public String getFolder() { return folder; }
    }

    /**
     * Perlengkapan yang bisa dipakai bersamaan. Sprite-nya berupa layer transparan yang
     * ditumpuk di atas frame pemain dengan nama animasi dan nomor frame yang sama.
     */
    public enum Equipment {
        BACKPACK("Backpack", "equipment/backpack", "equipment/icons/rucksack_lantern.png"),
        BANDANA("Bandana", "equipment/bandana", "equipment/icons/red_bandana.png"),
        GOGGLES("Goggles", "equipment/goggles", "equipment/icons/brass_goggles.png");

        private final String displayName;
        private final String folder;
        private final String icon;

        Equipment(String displayName, String folder, String icon) {
            this.displayName = displayName;
            this.folder = folder;
            this.icon = icon;
        }

        /** @return nama yang ditampilkan di layar karakter */
        public String getDisplayName() { return displayName; }

        /** @return folder layer sprite, misalnya {@code "equipment/goggles"} */
        public String getFolder() { return folder; }

        /** @return file ikon 32x32 relatif terhadap {@code asset/image/} */
        public String getIcon() { return icon; }
    }

    /**
     * Semua nama animasi pemain yang dipakai renderer. Setiap rompi dan perlengkapan
     * diharapkan punya folder dengan nama-nama ini.
     */
    public static final List<String> ANIMATIONS = List.of(
            "idle_down", "idle_left", "idle_right", "idle_up",
            "walk_down", "walk_left", "walk_right", "walk_up",
            "kick_down", "kick_left", "kick_right", "kick_up",
            "place_bomb", "hurt", "win");

    private Outfit outfit;
    private final EnumSet<Equipment> equipment;

    /** Tampilan awal: rompi Deeper tanpa perlengkapan. */
    public CharacterLook() {
        this(Outfit.DEEPER, EnumSet.noneOf(Equipment.class));
    }

    private CharacterLook(Outfit outfit, EnumSet<Equipment> equipment) {
        this.outfit = outfit;
        this.equipment = equipment;
    }

    /** @return rompi yang sedang dipilih */
    public synchronized Outfit getOutfit() {
        return outfit;
    }

    /**
     * Ganti rompi.
     *
     * @param outfit rompi baru, tidak boleh null
     * @throws IllegalArgumentException jika {@code outfit} null
     */
    public synchronized void setOutfit(Outfit outfit) {
        if (outfit == null) {
            throw new IllegalArgumentException("outfit tidak boleh null");
        }
        this.outfit = outfit;
    }

    /** @return true kalau perlengkapan {@code item} sedang dipakai */
    public synchronized boolean isWearing(Equipment item) {
        return item != null && equipment.contains(item);
    }

    /**
     * Pakai atau lepas satu perlengkapan.
     *
     * @param item perlengkapan, tidak boleh null
     * @param wearing true untuk dipakai, false untuk dilepas
     * @throws IllegalArgumentException jika {@code item} null
     */
    public synchronized void setWearing(Equipment item, boolean wearing) {
        if (item == null) {
            throw new IllegalArgumentException("equipment tidak boleh null");
        }
        if (wearing) {
            equipment.add(item);
        } else {
            equipment.remove(item);
        }
    }

    /**
     * Balik status pakai satu perlengkapan.
     *
     * @param item perlengkapan, tidak boleh null
     * @return true kalau setelah dipanggil perlengkapan itu sedang dipakai
     */
    public synchronized boolean toggle(Equipment item) {
        boolean next = !isWearing(item);
        setWearing(item, next);
        return next;
    }

    /** @return salinan perlengkapan yang dipakai (urut sesuai enum), tidak bisa diubah */
    public synchronized Set<Equipment> getEquipment() {
        return Collections.unmodifiableSet(EnumSet.copyOf(equipment));
    }

    /**
     * Folder sprite pemain untuk satu animasi sesuai rompi terpilih.
     *
     * @param animation nama animasi, misalnya {@code "walk_left"}
     * @return misalnya {@code "outfit/plum/walk_left"}
     */
    public synchronized String spriteFolder(String animation) {
        return outfit.getFolder() + "/" + animation;
    }

    /**
     * Folder layer perlengkapan yang dipakai untuk satu animasi, urut sesuai enum
     * (BACKPACK lalu BANDANA lalu GOGGLES), yaitu urutan menggambarnya dari bawah ke atas.
     *
     * @param animation nama animasi, misalnya {@code "walk_left"}
     * @return misalnya {@code ["equipment/goggles/walk_left"]}; kosong kalau tidak memakai apa pun
     */
    public synchronized List<String> layerFolders(String animation) {
        List<String> result = new ArrayList<>(equipment.size());
        for (Equipment item : equipment) {
            result.add(item.getFolder() + "/" + animation);
        }
        return result;
    }

    /**
     * Salinan independen dari tampilan saat ini. Dipakai renderer supaya satu frame
     * digambar dari state yang konsisten walaupun pilihan berubah di tengah jalan.
     *
     * @return CharacterLook baru dengan rompi dan perlengkapan yang sama
     */
    public synchronized CharacterLook copy() {
        return new CharacterLook(outfit, EnumSet.copyOf(equipment));
    }
}
