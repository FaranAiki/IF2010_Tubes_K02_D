package nabla.ui.javafx;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import nabla.game.Game;
import nabla.model.Player;
import nabla.model.block.Block;
import nabla.model.block.DestructibleBlock;
import nabla.model.block.IndestructibleBlock;
import nabla.model.block.ReinforcedBlock;
import nabla.model.bomb.Bomb;
import nabla.model.bomb.Explosion;
import nabla.model.enemy.BossEnemy;
import nabla.model.enemy.Hatchling;
import nabla.model.enemy.NormalEnemy;
import nabla.model.powerup.PowerUp;
import nabla.model.world.Map;
import nabla.singleton.Config;
import nabla.type.EnemyBehavior;
import nabla.type.GameState;
import nabla.type.TileType;
import nabla.util.Direction;
import nabla.util.Position;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * Menggambar state Game ke canvas pakai sprite dari asset/.
 * <p>
 * Logika game tetap per tile, jadi posisi gambar di-interpolasi (tween) antar tile
 * supaya jalannya halus. Animasi jalan hanya diputar selama tween berjalan.
 */
final class GameView {
    private static final double HUD_H = 48;
    private static final double SPRITE = 32;

    /* fps animasi, sengaja beda-beda biar ga kaku */
    private static final double WALK_FPS = 10;
    private static final double IDLE_FPS = 4;
    private static final double ENEMY_FPS = 6;
    private static final double ITEM_FPS = 5;
    private static final double PLACE_TIME = 0.24;
    private static final double DESTROY_TIME = 0.36;

    private final IdentityHashMap<Object, Tween> tweens = new IdentityHashMap<>();
    private final Set<Block> lastBlocks = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
    private final List<Effect> effects = new ArrayList<>();
    private Map lastMap;
    private Image backdrop;
    private int lastBombCount;
    private double placeUntil = -1;
    private double lastPlayerStepEnd = -1;

    private final Function<Double, Font> font;
    private final PlayerOutfit outfit;

    GameView(Function<Double, Font> font, PlayerOutfit outfit) {
        this.font = font;
        this.outfit = outfit;
    }

    void draw(GraphicsContext g, Game game, double w, double h, double t) {
        g.setImageSmoothing(false);
        synchronized (game) {
            Map map = game.getCurrentMap();
            if (map != null && map != lastMap) resetFor(map);
            SceneBackdrop.draw(g, map == null ? null : backdrop, w, h);
            if (map == null) return;

            int cols = map.getWidth();
            int rows = map.getHeight();
            /* kelipatan 16 px biar pixel art tetap tajam */
            double cell = Math.floor(Math.min(w / cols, (h - HUD_H) / rows) / 16) * 16;
            if (cell < 16) cell = Math.min(w / cols, (h - HUD_H) / rows);
            double ox = Math.floor((w - cell * cols) / 2);
            double oy = Math.floor(HUD_H + (h - HUD_H - cell * rows) / 2);

            g.setFill(Color.web("#0f0f1b"));
            g.fillRect(ox, oy, cols * cell, rows * cell);
            drawFloor(g, map, ox, oy, cell);
            trackDestroyedBlocks(map, t);
            for (Block b: map.getBlocks()) {
                if (!b.isActive()) continue;
                Image img = SpriteBank.image(blockFile(b));
                put(g, img, ox, oy, cell, b.getPosition().getRow(), b.getPosition().getCol());
            }
            drawEffects(g, ox, oy, cell, t);

            for (PowerUp p: game.getPowerUps()) {
                if (!p.isActive()) continue;
                Image img = SpriteBank.frame(powerUpFolder(p), (int) (t * ITEM_FPS));
                put(g, img, ox, oy, cell, p.getPosition().getRow(), p.getPosition().getCol());
            }

            for (Bomb b: game.getBombs()) {
                if (!b.isActive()) continue;
                /* makin dekat meledak, makin cepat kedipnya */
                double fps = b.getFuseTime() < 1.0 ? 12 : 6;
                Image img = SpriteBank.frame(bombFolder(b), (int) (t * fps));
                double[] v = visual(b, b.getPosition(), 0.12, t);
                put(g, img, ox, oy, cell, v[0], v[1]);
            }

            for (Explosion e: game.getExplosions()) {
                if (!e.isActive()) continue;
                drawExplosion(g, e, ox, oy, cell);
            }

            BossEnemy boss = game.getBoss();
            if (boss != null && boss.isActive()) {
                /* tile yg bakal kena ditandai selama warning (F05.3.1) */
                Image warn = SpriteBank.frame("effect/warning_tile", (int) (t * 8));
                for (Position p: boss.getWarningTiles()) {
                    put(g, warn, ox, oy, cell, p.getRow(), p.getCol());
                }
                Image hit = SpriteBank.frame("effect/boss_shockwave", (int) (t * 12));
                g.setFill(Color.rgb(239, 125, 87, 0.45));
                for (Position p: boss.getActiveAttackTiles()) {
                    g.fillRect(Math.round(ox + p.getCol() * cell), Math.round(oy + p.getRow() * cell), cell, cell);
                    put(g, hit, ox, oy, cell, p.getRow(), p.getCol());
                }
            }

            for (NormalEnemy e: game.getEnemies()) {
                if (!e.isActive()) continue;
                double step = e.getSpeed() > 0 ? Math.min(0.5, 0.35 / e.getSpeed()) : 0.35;
                double[] v = visual(e, e.getPosition(), step, t);
                put(g, SpriteBank.frame(enemyFolder(e), (int) (t * ENEMY_FPS)), ox, oy, cell, v[0], v[1]);
            }

            if (boss != null && boss.isActive()) {
                double[] v = visual(boss, boss.getPosition(), 0.2, t);
                put(g, SpriteBank.frame(bossFolder(boss), (int) (t * IDLE_FPS)), ox, oy, cell, v[0], v[1]);
            }

            Player player = game.getPlayer();
            if (player != null) {
                drawPlayer(g, game, player, ox, oy, cell, t);
            }

            Position exit = map.getExit();
            boolean exitUnlocked = game.isExitUnlocked();
            if (exit != null) {
                drawExitMarker(g, exit, exitUnlocked, ox, oy, cell);
            }
            drawHud(g, game, player, w, exit != null, exitUnlocked);
        }
    }

    /* ---------------- player ---------------- */

    private void drawPlayer(GraphicsContext g, Game game, Player p, double ox, double oy, double cell, double t) {
        int bombs = game.getBombs().size();
        if (bombs > lastBombCount) placeUntil = t + PLACE_TIME;
        lastBombCount = bombs;

        /* gunakan targetPosition untuk visual interpolasi saat sedang bergerak */
        Position visualTarget = p.getTargetPosition() != null ? p.getTargetPosition() : p.getPosition();
        Tween tw = tweens.get(p);
        double[] v = visual(p, visualTarget, p.getStepTime(), t);
        tw = tweens.get(p);
        if (tw.moving(t)) lastPlayerStepEnd = tw.start + tw.dur;

        String dir = dirName(p.getDirection());
        String folder;
        int frame;
        GameState state = game.getGameState();
        if (state == GameState.WIN) {
            folder = "win";
            frame = (int) (t * IDLE_FPS * 1.5);
        } else if (t < placeUntil) {
            folder = "place_bomb";
            frame = (int) ((1 - (placeUntil - t) / PLACE_TIME) * 4);
        } else if (p.isKicking()) {
            folder = "kick_" + dir;
            double kickProgress = 1.0 - p.getKickTime() / (1.0 / Config.BOMB_KICK_SPEED * 2.0);
            frame = (int) (kickProgress * 4);
        } else if (t - lastPlayerStepEnd < 0.06) {
            /* jeda kecil antar langkah supaya animasi jalan tidak reset tiap tile */
            folder = "walk_" + dir;
            frame = (int) (t * WALK_FPS);
        } else {
            folder = "idle_" + dir;
            frame = (int) (t * IDLE_FPS);
        }

        if (p.isInvulnerable()) {
            if (((int) (t * 12)) % 2 == 0) return; /* kedip ala NES */
            folder = "hurt";
            frame = (int) (t * 8);
        }
        outfit.draw(g, folder, frame, Math.round(ox + v[1] * cell),
                Math.round(oy + v[0] * cell), cell);
    }

    private static String dirName(Direction d) {
        if (d == null) return "down";
        return switch (d) {
            case UP -> "up";
            case LEFT -> "left";
            case RIGHT -> "right";
            default -> "down";
        };
    }

    /* ---------------- tiles & blocks ---------------- */

    private void drawFloor(GraphicsContext g, Map map, double ox, double oy, double cell) {
        TileType[][] tiles = map.getTiles();
        Image floor = SpriteBank.image("tile/tile_walkable.png");
        for (int r = 0; r < map.getHeight(); r++) {
            for (int c = 0; c < map.getWidth(); c++) {
                put(g, floor, ox, oy, cell, r, c);
                String f = terrainFile(tiles[r][c]);
                if (f != null) put(g, SpriteBank.image(f), ox, oy, cell, r, c);
            }
        }
    }

    static String terrainFile(TileType t) {
        if (t == null) return null;
        return switch (t) {
            case WATER -> "tile/tile_water.png";
            case ICE -> "tile/tile_ice.png";
            case LAVA -> "tile/tile_lava_dormant.png";
            case LASER -> "tile/tile_laser_active.png";
            case SWITCH -> "tile/tile_switch.png";
            case GATE_CLOSED -> "tile/tile_gate_closed.png";
            case GATE_OPEN -> "tile/tile_gate_open.png";
            case EXIT -> "tile/tile_exit.png";
            default -> null;
        };
    }

    private static String blockFile(Block b) {
        if (b instanceof IndestructibleBlock) return "tile/tile_indestructible.png";
        if (b instanceof ReinforcedBlock) return "tile/tile_reinforced.png";
        if (b instanceof DestructibleBlock) return "tile/tile_destructible.png";
        return "tile/tile_indestructible.png";
    }

    private void trackDestroyedBlocks(Map map, double t) {
        Set<Block> now = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        for (Block b: map.getBlocks()) {
            if (b.isActive()) now.add(b);
        }
        for (Block old: lastBlocks) {
            if (!now.contains(old)) {
                effects.add(new Effect("effect/block_destroy", old.getPosition(), t, DESTROY_TIME));
            }
        }
        lastBlocks.clear();
        lastBlocks.addAll(now);
    }

    private void drawEffects(GraphicsContext g, double ox, double oy, double cell, double t) {
        Iterator<Effect> it = effects.iterator();
        while (it.hasNext()) {
            Effect e = it.next();
            double k = (t - e.start) / e.dur;
            if (k >= 1) {
                it.remove();
                continue;
            }
            put(g, SpriteBank.frame(e.folder, (int) (k * 4)), ox, oy, cell, e.pos.getRow(), e.pos.getCol());
        }
    }

    /* ---------------- explosion ---------------- */

    private static final int[] BLAST_SEQ = {0, 1, 2, 3, 3, 2, 1, 0};

    private void drawExplosion(GraphicsContext g, Explosion e, double ox, double oy, double cell) {
        double k = 1 - e.getDuration() / Config.EXPLOSION_DURATION;
        int idx = BLAST_SEQ[Math.max(0, Math.min(BLAST_SEQ.length - 1, (int) (k * BLAST_SEQ.length)))];

        Position c = e.getPosition();
        List<Position> tiles = e.getTiles();
        if (tiles == null || tiles.isEmpty()) tiles = List.of(c);
        Set<String> set = new HashSet<>();
        for (Position p: tiles) set.add(p.getRow() + "," + p.getCol());

        for (Position p: tiles) {
            int dr = Integer.signum(p.getRow() - c.getRow());
            int dc = Integer.signum(p.getCol() - c.getCol());
            String folder;
            if (dr == 0 && dc == 0) {
                folder = "effect/explosion_center";
            } else {
                boolean end = !set.contains((p.getRow() + dr) + "," + (p.getCol() + dc));
                if (end) {
                    folder = "effect/explosion_end_" + (dr < 0 ? "up" : dr > 0 ? "down" : dc < 0 ? "left" : "right");
                } else {
                    folder = dr != 0 ? "effect/explosion_vertical" : "effect/explosion_horizontal";
                }
            }
            put(g, SpriteBank.frame(folder, idx), ox, oy, cell, p.getRow(), p.getCol());
        }
    }

    private void drawExitMarker(GraphicsContext g, Position exit, boolean unlocked,
                                double ox, double oy, double cell) {
        double x = Math.round(ox + exit.getCol() * cell);
        double y = Math.round(oy + exit.getRow() * cell);
        double size = Math.min(8, cell / 5);
        double center = x + cell / 2;
        double badgeY = Math.max(HUD_H + 1, y - size - 8);
        double badgeWidth = size * 4 + 8;
        Color ink = unlocked ? Color.web("#a7f070") : Color.web("#ffd083");

        g.save();
        g.setStroke(ink);
        g.setLineWidth(2);
        g.strokeRect(x + 1, y + 1, cell - 2, cell - 2);
        g.setFill(Color.web("#121522"));
        g.fillRect(center - badgeWidth / 2, badgeY, badgeWidth, size + 5);
        g.setFill(ink);
        g.setFont(font.apply(size));
        g.setTextAlign(javafx.scene.text.TextAlignment.CENTER);
        g.fillText("EXIT", center, badgeY + size + 2);
        g.restore();
    }

    /* ---------------- HUD ---------------- */

    private void drawHud(GraphicsContext g, Game game, Player p, double w,
                         boolean hasExit, boolean exitUnlocked) {
        g.setFill(Color.web("#1a1c2c"));
        g.fillRect(0, 0, w, HUD_H);
        g.setFill(Color.web("#333c57"));
        g.fillRect(0, HUD_H - 4, w, 4);

        double x = 16;
        double iy = 8;
        if (p != null) {
            Image heart = SpriteBank.frame("powerup/powerup_heart", 0);
            for (int i = 0; i < p.getLives(); i++) {
                g.drawImage(heart, x, iy, SPRITE, SPRITE);
                x += 26;
            }
            x += 16;
            x = hudStat(g, SpriteBank.frame("bomb/" + bombFolderName(p.getSelectedBombType()), 0),
                    (p.getBombCapacity() - p.getActiveBombs()) + "/" + p.getBombCapacity(), x, iy);
            x = hudStat(g, SpriteBank.frame("powerup/powerup_fire_up", 0), String.valueOf(p.getBlastRange()), x, iy);
        }

        g.setFont(font.apply(14.0));
        g.setFill(Color.web("#f4f4f4"));
        String right = String.format("%06d", game.getScore());
        g.fillText(right, w - 16 - right.length() * 14, 23);
        if (hasExit) {
            g.setFont(font.apply(8.0));
            g.setFill(exitUnlocked ? Color.web("#a7f070") : Color.web("#ffd083"));
            g.setTextAlign(javafx.scene.text.TextAlignment.RIGHT);
            g.fillText(exitUnlocked ? "EXIT OPEN" : "EXIT LOCKED", w - 16, 38);
            g.setTextAlign(javafx.scene.text.TextAlignment.LEFT);
        }
        g.setFont(font.apply(14.0));
        int time = (int) Math.max(0, Math.ceil(game.getTimer()));
        String clock = String.format("%d:%02d", time / 60, time % 60);
        g.setFill(time <= 30 ? Color.web("#ef7d57") : Color.web("#94b0c2"));
        g.fillText(clock, w / 2 - clock.length() * 7, 30);

        if (p != null && p.isRemoteUnlocked()) {
            String remoteHint = game.hasActiveRemoteBomb() ? "E DETONATE"
                    : p.getSelectedBombType() == nabla.type.BombType.REMOTE ? "SPACE PLANT" : "Q REMOTE";
            g.setFont(font.apply(8.0));
            g.setFill(Color.web("#ffcd75"));
            g.setTextAlign(javafx.scene.text.TextAlignment.CENTER);
            g.fillText(remoteHint, w / 2, 42);
            g.setTextAlign(javafx.scene.text.TextAlignment.LEFT);
        }

        /* F05: health dan fase boss */
        BossEnemy boss = game.getBoss();
        if (boss != null && boss.isActive()) {
            String bossInfo = boss.getName().toUpperCase(java.util.Locale.ROOT) + " "
                    + boss.getHealth().getCurrent() + "/" + boss.getHealth().getMax()
                    + " F" + boss.getCurrentPhase();
            g.setFont(font.apply(12.0));
            g.setFill(boss.isVulnerable() ? Color.web("#a7f070") : Color.web("#b13e53"));
            g.fillText(bossInfo, w / 2 + 70, 22);
            String status;
            if (boss.isVulnerable()) {
                status = String.format(java.util.Locale.ROOT, "VULNERABLE %.1fs",
                        Math.ceil(boss.getVulnerableTimeRemaining() * 10) / 10.0);
            } else {
                String attack = boss.getCurrentAttackName();
                status = attack != null ? attack.toUpperCase(java.util.Locale.ROOT) : "ARMORED";
            }
            g.setFont(font.apply(8.0));
            g.setFill(Color.web("#f4f4f4"));
            g.fillText(status, w / 2 + 70, 37);
        }
    }

    private double hudStat(GraphicsContext g, Image icon, String text, double x, double y) {
        if (icon != null) g.drawImage(icon, x, y, SPRITE, SPRITE);
        g.setFont(font.apply(12.0));
        g.setFill(Color.web("#f4f4f4"));
        g.fillText(text, x + 34, 30);
        return x + 34 + text.length() * 12 + 20;
    }

    /* ---------------- helpers ---------------- */

    private static String bombFolder(Bomb b) {
        return "bomb/" + bombFolderName(b.getType());
    }

    private static String bombFolderName(nabla.type.BombType t) {
        if (t == null) return "normal_bomb";
        return switch (t) {
            case PUMPED -> "pumped_bomb";
            case REMOTE -> "remote_bomb";
            default -> "normal_bomb";
        };
    }

    /** Sprite Normal Enemy: Hatchling, chase (patrol/aggro), atau patrol. */
    private static String enemyFolder(NormalEnemy e) {
        if (e instanceof Hatchling) return "enemy/normal/enemy_hatchling";
        if (e.getBehavior() == EnemyBehavior.CHASE) {
            return e.isChasing() ? "enemy/normal/enemy_chase_aggro" : "enemy/normal/enemy_chase_patrol";
        }
        return "enemy/normal/enemy_patrol";
    }

    /** Sprite boss: folder per nama boss, animasi attack/vulnerable/idle sesuai state. */
    private static String bossFolder(BossEnemy boss) {
        String anim;
        if (boss.isVulnerable()) anim = "vulnerable";
        else if (boss.getState() == BossEnemy.State.WARNING || boss.getState() == BossEnemy.State.ACTIVE) anim = "attack";
        else anim = "idle";
        return "enemy/boss/boss_" + boss.getName().toLowerCase(java.util.Locale.ROOT) + "/" + anim;
    }

    private static String powerUpFolder(PowerUp p) {
        String n = p.getClass().getSimpleName();
        if (n.startsWith("BombUp")) return "powerup/powerup_bomb_up";
        if (n.startsWith("FireUp")) return "powerup/powerup_fire_up";
        if (n.startsWith("Heart")) return "powerup/powerup_heart";
        if (n.startsWith("Remote")) return "powerup/powerup_remote_detonator";
        return "powerup/powerup_speed_up";
    }

    private static void put(GraphicsContext g, Image img, double ox, double oy, double cell, double row, double col) {
        if (img == null) return;
        g.drawImage(img, Math.round(ox + col * cell), Math.round(oy + row * cell), cell, cell);
    }

    /** Posisi tampilan (row, col) hasil tween dari tile lama ke tile baru. */
    private double[] visual(Object key, Position p, double dur, double t) {
        Tween tw = tweens.get(key);
        if (tw == null) {
            tw = new Tween(p.getRow(), p.getCol(), t);
            tweens.put(key, tw);
        }
        if (tw.toR != p.getRow() || tw.toC != p.getCol()) {
            double[] cur = tw.at(t);
            /* lompat jauh (respawn) langsung pindah, ga di-tween */
            if (Math.abs(p.getRow() - cur[0]) + Math.abs(p.getCol() - cur[1]) > 1.5) {
                tw.snap(p.getRow(), p.getCol(), t);
            } else {
                double dist = Math.sqrt(Math.pow(p.getRow() - cur[0], 2) + Math.pow(p.getCol() - cur[1], 2));
                tw.fromR = cur[0];
                tw.fromC = cur[1];
                tw.toR = p.getRow();
                tw.toC = p.getCol();
                tw.start = t;
                tw.dur = Math.max(0.05, dur * Math.max(0.35, dist));
            }
        }
        return tw.at(t);
    }

    private void resetFor(Map map) {
        tweens.clear();
        effects.clear();
        lastBlocks.clear();
        for (Block b: map.getBlocks()) if (b.isActive()) lastBlocks.add(b);
        lastBombCount = 0;
        placeUntil = -1;
        lastPlayerStepEnd = -1;
        backdrop = SceneBackdrop.load("white_glacier");
        lastMap = map;
    }

    private static final class Tween {
        double fromR, fromC, start, dur = 0.1;
        int toR, toC;

        Tween(int r, int c, double t) {
            snap(r, c, t);
        }

        void snap(int r, int c, double t) {
            fromR = toR = r;
            fromC = toC = c;
            start = t - 1;
        }

        boolean moving(double t) {
            return t - start < dur;
        }

        double[] at(double t) {
            double k = Math.min(1, (t - start) / dur);
            return new double[]{fromR + (toR - fromR) * k, fromC + (toC - fromC) * k};
        }
    }

    private record Effect(String folder, Position pos, double start, double dur) {
    }
}
