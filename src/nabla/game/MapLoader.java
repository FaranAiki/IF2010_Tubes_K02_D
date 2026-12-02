package nabla.game;

import nabla.exception.InvalidMapException;
import nabla.model.world.Map;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Map Loader memuat map dari file atau dari layout string.
 * <p>
 * <b>Design Pattern Single Responsibility</b> dengan memisahkan loading map dari map itu sendiri
 * Karena MapLoader berhubungan langsung dengan game, sementara Map tidak harus berhubungan
 * dengan Game
 * <p>
 * Format file map: baris pertama adalah nama map, baris berikutnya adalah layout
 * (lihat {@link Map#fromLayout(String, String)}). Baris kosong di awal dan akhir diabaikan.
 */
public class MapLoader {
    /** Lokasi file map bawaan, relatif terhadap direktori kerja. */
    public static final Path DEFAULT_MAP_FILE = Path.of("config", "map.conf");
    /** Direktori berisi file-file map yang bisa dipilih pemain. */
    public static final Path MAP_DIRECTORY = Path.of("map");

    /**
     * Muat map bawaan dari {@link #DEFAULT_MAP_FILE}, validasi, lalu mulai game.
     *
     * @throws InvalidMapException jika file tidak bisa dibaca atau map tidak valid;
     *         dalam hal ini {@code game} tidak diinisialisasi
     */
    public void loadDefaultMap(Game game) {
        game.initialize(loadFromFile(DEFAULT_MAP_FILE));
    }

    /**
     * Buat map dari nama dan layout, validasi, lalu mulai game.
     *
     * @throws InvalidMapException jika map tidak valid; {@code game} tidak diinisialisasi
     */
    public void loadMap(Game game, String name, String layout) {
        Map map = Map.fromLayout(name, layout);
        map.validate();
        game.initialize(map);
    }

    /**
     * Muat map dari file path, validasi, lalu mulai game.
     *
     * @throws InvalidMapException jika file tidak bisa dibaca atau map tidak valid
     */
    public void loadMap(Game game, Path path) {
        game.initialize(loadFromFile(path));
    }

    /**
     * Daftar semua file map (*.conf) di {@link #MAP_DIRECTORY}, terurut berdasarkan nama file.
     *
     * @return daftar path map; kosong jika direktori tidak ada atau tidak bisa dibaca
     */
    public static List<Path> listMapFiles() {
        if (!Files.isDirectory(MAP_DIRECTORY)) {
            return List.of();
        }
        try (var stream = Files.list(MAP_DIRECTORY)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".conf"))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    /**
     * Baca file map, ubah menjadi {@link Map}, lalu validasi sesuai F00.3.
     * <p>
     * Baris pertama (yang tidak kosong) dipakai sebagai nama map, sisanya sebagai layout.
     * Akhir baris {@code \n} maupun {@code \r\n} sama-sama diterima.
     *
     * @param path lokasi file map
     * @return map yang sudah lolos validasi
     * @throws InvalidMapException jika file tidak ditemukan, tidak bisa dibaca, kosong,
     *         tidak berisi layout, atau layout-nya tidak valid
     */
    public static Map loadFromFile(Path path) {
        List<String> lines = readLines(path);

        /* Buang baris kosong di awal dan akhir file */
        int start = 0;
        int end = lines.size();
        while (start < end && lines.get(start).isBlank()) start++;
        while (end > start && lines.get(end - 1).isBlank()) end--;

        if (start == end) {
            throw new InvalidMapException("File map kosong: " + path.toAbsolutePath());
        }

        String name = lines.get(start).trim();
        if (end - start == 1) {
            throw new InvalidMapException("File map " + path.toAbsolutePath()
                    + " hanya berisi nama \"" + name + "\" tanpa layout");
        }

        String layout = String.join("\n", lines.subList(start + 1, end));
        Map map = Map.fromLayout(name, layout);
        map.validate();
        return map;
    }

    /* Baca semua baris file; IOException diubah jadi InvalidMapException dengan pesan jelas */
    private static List<String> readLines(Path path) {
        try {
            List<String> lines = new ArrayList<>(Files.readAllLines(path));
            /* Buang BOM UTF-8 jika file disimpan oleh editor Windows */
            if (!lines.isEmpty() && lines.get(0).startsWith("﻿")) {
                lines.set(0, lines.get(0).substring(1));
            }
            return lines;
        } catch (NoSuchFileException e) {
            throw new InvalidMapException("File map tidak ditemukan: " + path.toAbsolutePath(), e);
        } catch (IOException e) {
            throw new InvalidMapException("File map tidak bisa dibaca: " + path.toAbsolutePath()
                    + " (" + e.getClass().getSimpleName() + ": " + e.getMessage() + ")", e);
        }
    }
}
