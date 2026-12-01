package nabla.ui.javafx;

import javafx.application.Platform;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import nabla.game.Game;
import nabla.type.GameState;
import nabla.ui.IMixer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;

/**
 * Mixer JavaFX menggunakan MediaPlayer.
 * <p>
 * Mapping BGM: MENU/HOW_TO_PLAY/MAP_MAKER/PAUSED/WIN/LOSE -> menu,
 * PLAYING tanpa boss aktif -> first, PLAYING dengan boss aktif -> second.
 * Third disiapkan untuk dipakai nanti (buat ngelawan second phase boss kalo ga salah).
 */
public class JavaFXMixer implements IMixer {
    private static final Path MUSIC_DIR = Path.of("asset", "sound", "music");

    private enum Track {
        MENU("menu.mp3"),
        FIRST("first.mp3"),
        SECOND("second.mp3"),
        THIRD("third.mp3");

        final String file;
        Track(String file) { this.file = file; }
    }

    private final Map<Track, MediaPlayer> players = new EnumMap<>(Track.class);
    private volatile boolean running = false;
    private volatile Track currentTrack = null;

    @Override
    public void start() {
        if (running) return;
        running = true;
        Platform.runLater(this::preload);
    }

    private void preload() {
        for (Track track : Track.values()) {
            Path path = MUSIC_DIR.resolve(track.file);
            if (!Files.exists(path)) continue;
            try {
                Media media = new Media(path.toUri().toString());
                MediaPlayer player = new MediaPlayer(media);
                player.setCycleCount(MediaPlayer.INDEFINITE);
                player.setVolume(0.45);
                players.put(track, player);
            } catch (Exception e) {
                System.err.println("Gagal load musik " + path + ": " + e.getMessage());
            }
        }
        Track desired = currentTrack;
        if (desired != null) {
            play(desired);
        }
    }

    @Override
    public void stop() {
        running = false;
        Platform.runLater(() -> {
            for (MediaPlayer player : players.values()) {
                try {
                    player.stop();
                    player.dispose();
                } catch (Exception ignored) {
                }
            }
            players.clear();
            currentTrack = null;
        });
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public void sync(GameState state, Game game) {
        if (!running || state == null) return;
        Track desired = desiredTrack(state, game);
        if (desired == currentTrack) return;
        currentTrack = desired;
        Platform.runLater(() -> play(desired));
    }

    private Track desiredTrack(GameState state, Game game) {
        if (state == GameState.PLAYING) {
            if (game != null && game.getBoss() != null && game.getBoss().isActive()) {
                return Track.SECOND;
            }
            return Track.FIRST;
        }
        return Track.MENU;
    }

    private void play(Track track) {
        if (!running) return;
        MediaPlayer desiredPlayer = track == null ? null : players.get(track);
        if (track != null && desiredPlayer == null) {
            /* player belum siap / file belum ada, izinkan retry sync berikutnya */
            if (currentTrack == track) {
                currentTrack = null;
            }
            return;
        }
        for (Map.Entry<Track, MediaPlayer> entry : players.entrySet()) {
            MediaPlayer player = entry.getValue();
            if (entry.getKey() == track) continue;
            try {
                if (player.getStatus() == MediaPlayer.Status.PLAYING) {
                    player.stop();
                }
            } catch (Exception ignored) {
            }
        }
        if (desiredPlayer == null) return;
        try {
            if (desiredPlayer.getStatus() != MediaPlayer.Status.PLAYING) {
                desiredPlayer.play();
            }
        } catch (Exception e) {
            System.err.println("Gagal play musik " + track.file + ": " + e.getMessage());
        }
    }
}
