package nabla.game;

import nabla.model.Entity;
import nabla.model.Player;
import nabla.model.block.IndestructibleBlock;
import nabla.model.collision.CollisionChecker;
import nabla.model.enemy.EnemyContext;
import nabla.model.enemy.Hatchling;
import nabla.model.enemy.NormalEnemy;
import nabla.model.world.Map;
import nabla.type.TileType;
import nabla.ui.SoundEvent;
import nabla.util.Position;

/**
 * GameEnemyContext sebagai implementasi {@link EnemyContext} di atas {@link Game} (F05).
 * <p>
 * <ul>
 *   <li><b>Design Pattern Adapter</b> menerjemahkan kebutuhan enemy ke Map, CollisionChecker,
 *       dan list di Game.</li>
 * </ul>
 * Method-nya dipanggil dari thread EnemyLoop dan dari Game.initialize (hitung jalur patrol),
 * keduanya sambil memegang {@code synchronized (game)}, jadi aman terhadap thread GameLoop dan renderer.
 */
public class GameEnemyContext implements EnemyContext {
    private final Game game;

    public GameEnemyContext(Game game) {
        this.game = game;
    }

    @Override
    public boolean isInside(Position pos) {
        Map map = game.getCurrentMap();
        return map != null && pos != null
                && pos.getRow() >= 0 && pos.getRow() < map.getHeight()
                && pos.getCol() >= 0 && pos.getCol() < map.getWidth();
    }

    @Override
    public boolean isWalkable(Position pos, Entity mover) {
        CollisionChecker checker = game.getCollisionChecker();
        return checker != null && checker.isWalkable(pos, mover);
    }

    @Override
    public boolean isBlockAt(Position pos) {
        Map map = game.getCurrentMap();
        return map != null && map.getBlockAt(pos) != null;
    }

    @Override
    public boolean isWall(Position pos) {
        if (!isInside(pos)) return true;
        return game.getCurrentMap().getBlockAt(pos) instanceof IndestructibleBlock;
    }

    @Override
    public boolean isStaticWalkable(Position pos) {
        if (!isInside(pos)) return false;
        Map map = game.getCurrentMap();
        return map.getTiles()[pos.getRow()][pos.getCol()] != TileType.GATE_CLOSED
                && map.getBlockAt(pos) == null;
    }

    @Override
    public Player getPlayer() {
        return game.getPlayer();
    }

    @Override
    public void spawnEnemy(NormalEnemy enemy) {
        game.getEnemies().add(enemy);
    }

    @Override
    public int countActiveHatchlings() {
        int n = 0;
        for (NormalEnemy e: game.getEnemies()) {
            if (e instanceof Hatchling && e.isActive()) n++;
        }
        return n;
    }

    @Override
    public void emit(SoundEvent event) {
        GameEventListener listener = game.getEventListener();
        if (listener == null || event == null) return;
        try {
            listener.onSound(event);
        } catch (Exception ignored) {
            /* suara gagal tidak boleh menghentikan game */
        }
    }
}
