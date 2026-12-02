package nabla.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * RandomPicker sebagai pemilih acak generik (F05.3.1).
 * <p>
 * Dipakai BossEnemy buat milih serangan secara acak. Serangan yang sama tidak dipilih dua kali
 * berturut-turut kalau masih ada pilihan lain.
 * <ul>
 *   <li><b>Generics</b> bisa dipakai untuk tipe apa pun, ga cuma serangan boss
 *       ({@code RandomPicker<BossAttack>}).</li>
 * </ul>
 *
 * @param <T> tipe pilihan
 */
public class RandomPicker<T> {
    private final Random random;

    public RandomPicker(Random random) {
        this.random = random;
    }

    /**
     * Pilih satu elemen acak dari {@code options}, menghindari {@code last}
     * kalau ada pilihan lain.
     *
     * @throws IllegalArgumentException kalau options null atau kosong
     */
    public T pickExcluding(List<T> options, T last) {
        if (options == null || options.isEmpty()) {
            throw new IllegalArgumentException("options tidak boleh kosong");
        }
        List<T> pool = new ArrayList<>(options);
        if (pool.size() > 1) {
            pool.remove(last);
        }
        return pool.get(random.nextInt(pool.size()));
    }

    /** Pilih satu elemen acak. */
    public T pick(List<T> options) {
        return pickExcluding(options, null);
    }

    public Random getRandom() {
        return random;
    }
}
