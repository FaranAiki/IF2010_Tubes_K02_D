package nabla.ui.javafx;

import javafx.application.Platform;
import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import nabla.game.Game;
import nabla.type.GameState;
import nabla.ui.IMixer;
import nabla.ui.SoundEvent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;

/**
 * Mixer JavaFX menggunakan MediaPlayer untuk BGM dan AudioClip untuk SFX.
 * <p>
 * Mapping BGM: MENU/HOW_TO_PLAY/MAP_SELECT/MAP_MAKER/PAUSED/WIN/LOSE -> menu,
 * PLAYING tanpa boss aktif -> first, PLAYING dengan boss aktif -> second.
 * Third disiapkan untuk dipakai nanti.
 */
public class JavaFXMixer implements IMixer {
    private static final Path MUSIC_DIR = Path.of("asset", "sound", "music");
    private static final Path SFX_DIR = Path.of("asset", "sound", "effect");
    private static final double BGM_VOLUME = 0.85;
    private static final double SFX_VOLUME = 1.0;

    private enum Track {
        MENU("menu.mp3"),
        FIRST("first.mp3"),
        SECOND("second.mp3"),
        THIRD("third.mp3");

        final String file;
        Track(String file) { this.file = file; }
    }

    private static final Map<SoundEvent, String> SFX_FILES = Map.ofEntries(
            Map.entry(SoundEvent.BOMB_PLACE, "bomb_place.wav"),
            Map.entry(SoundEvent.EXPLOSION_NORMAL, "explosion_normal.wav"),
            Map.entry(SoundEvent.EXPLOSION_PUMPED, "explosion_pumped.wav"),
            Map.entry(SoundEvent.BLOCK_BREAK, "block_break.wav"),
            Map.entry(SoundEvent.ENEMY_HIT, "enemy_hit.wav"),
            Map.entry(SoundEvent.PLAYER_HIT, "player_hit.wav"),
            Map.entry(SoundEvent.POWERUP_PICKUP, "powerup_pickup.wav"),
            Map.entry(SoundEvent.BOMB_KICK, "bomb_kick.wav"),
            Map.entry(SoundEvent.REMOTE_DETONATE, "remote_detonate.wav"),
            Map.entry(SoundEvent.MENU_SELECT, "menu_select.wav"),
            Map.entry(SoundEvent.GAME_OVER, "game_over.wav"),
            Map.entry(SoundEvent.WIN, "win_jingle.wav"),
            Map.entry(SoundEvent.BOSS_WARNING, "boss_warning.wav"),
            Map.entry(SoundEvent.SWITCH_GATE, "switch_gate.wav")
    );

    private final Map<Track, MediaPlayer> players = new EnumMap<>(Track.class);
    private final Map<SoundEvent, AudioClip> sfx = new EnumMap<>(SoundEvent.class);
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
                player.setVolume(BGM_VOLUME);
                players.put(track, player);
            } catch (Exception e) {
                System.err.println("Gagal load musik " + path + ": " + e.getMessage());
            }
        }
        for (Map.Entry<SoundEvent, String> entry : SFX_FILES.entrySet()) {
            Path path = SFX_DIR.resolve(entry.getValue());
            if (!Files.exists(path)) continue;
            try {
                AudioClip clip = new AudioClip(path.toUri().toString());
                clip.setVolume(SFX_VOLUME);
                sfx.put(entry.getKey(), clip);
            } catch (Exception e) {
                System.err.println("Gagal load SFX " + path + ": " + e.getMessage());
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
            sfx.clear();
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

    @Override
    public void play(SoundEvent event) {
        if (!running || event == null) return;
        Platform.runLater(() -> {
            AudioClip clip = sfx.get(event);
            if (clip != null) {
                try {
                    clip.play();
                } catch (Exception ignored) {
                }
            }
        });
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
            desiredPlayer.setVolume(BGM_VOLUME);
            if (desiredPlayer.getStatus() != MediaPlayer.Status.PLAYING) {
                desiredPlayer.play();
            }
        } catch (Exception e) {
            System.err.println("Gagal play musik " + track.file + ": " + e.getMessage());
        }
    }
}
