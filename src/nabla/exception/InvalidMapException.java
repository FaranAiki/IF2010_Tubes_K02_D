package nabla.exception;

import java.util.Collections;
import java.util.List;

/**
 * Exception yang dilemparkan ketika peta game tidak memenuhi validasi F00.3.
 *
 * <p>Digunakan oleh {@link nabla.model.world.Map#validate()} dan
 * {@link nabla.model.world.Map#fromLayout(String, String)} (misalnya simbol tidak dikenal) untuk
 * memberitahukan bahwa layout peta tidak valid (misalnya tidak ada spawn player,
 * tidak ada pintu keluar, atau jumlah enemy spawn tidak sesuai)
 * [atau ketentuan lainnya].
 *
 * <p>Satu exception dapat membawa banyak kesalahan sekaligus agar pembuat map
 * bisa memperbaiki semuanya dalam sekali jalan.
 */
public class InvalidMapException extends RuntimeException {
    /* Daftar kesalahan; berisi satu elemen jika dibuat dari satu pesan */
    private final List<String> errors;

    /**
     * Buat exception dengan satu pesan kesalahan.
     *
     * @param message pesan kesalahan
     */
    public InvalidMapException(String message) {
        super(message);
        this.errors = Collections.singletonList(message);
    }

    /**
     * Buat exception dengan satu pesan kesalahan dan penyebab aslinya
     * (misalnya {@link java.io.IOException} saat file map tidak bisa dibaca).
     *
     * @param message pesan kesalahan
     * @param cause   exception penyebab
     */
    public InvalidMapException(String message, Throwable cause) {
        super(message, cause);
        this.errors = Collections.singletonList(message);
    }

    /**
     * Buat exception yang berisi seluruh kesalahan hasil validasi.
     *
     * @param errors daftar kesalahan, tidak boleh kosong
     */
    public InvalidMapException(List<String> errors) {
        super(formatErrors(errors));
        this.errors = List.copyOf(errors);
    }

    /**
     * @return daftar kesalahan (read-only)
     */
    public List<String> getErrors() {
        return errors;
    }

    private static String formatErrors(List<String> errors) {
        StringBuilder sb = new StringBuilder("Map tidak valid (" + errors.size() + " kesalahan):");
        for (String error : errors) {
            sb.append(System.lineSeparator()).append("- ").append(error);
        }
        return sb.toString();
    }
}
