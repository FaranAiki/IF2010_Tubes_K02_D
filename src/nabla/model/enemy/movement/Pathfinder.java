package nabla.model.enemy.movement;

import nabla.model.Entity;
import nabla.model.enemy.EnemyContext;
import nabla.util.Direction;
import nabla.util.Position;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.function.Predicate;

/**
 * Pathfinder sebagai pencari jalur BFS di grid map (F05.2).
 * <p>
 * Map cuma 14 × 10 tile, jadi BFS penuh tiap langkah tetap murah. BFS dipakai biar enemy
 * bisa memutari tembok dan ga macet kayak gerak "lurus ke arah target".
 */
public final class Pathfinder {

    private Pathfinder() {
    }

    /**
     * Langkah pertama dari jalur terpendek {@code from -> to}.
     * Tile tujuan selalu dianggap bisa dicapai (misalnya tile player).
     */
    public static Optional<Direction> nextStep(Position from, Position to, EnemyContext ctx, Entity mover) {
        List<Position> path = findPath(from, to, p -> p.equals(to) || ctx.isWalkable(p, mover), ctx);
        if (path.isEmpty()) return Optional.empty();
        return Optional.ofNullable(directionBetween(from, path.get(0)));
    }

    /**
     * Jalur terpendek dari {@code from} ke {@code to} (tidak termasuk {@code from}).
     *
     * @param passable tile mana yang boleh dilewati
     * @return daftar tile berurutan, kosong kalau tidak ada jalur atau from == to
     */
    public static List<Position> findPath(Position from, Position to, Predicate<Position> passable, EnemyContext ctx) {
        if (from == null || to == null || from.equals(to)) return Collections.emptyList();

        Map<Position, Position> parent = new HashMap<>();
        Queue<Position> queue = new ArrayDeque<>();
        Position start = copy(from);
        parent.put(start, start);
        queue.add(start);

        while (!queue.isEmpty()) {
            Position cur = queue.poll();
            if (cur.equals(to)) {
                return rebuild(parent, start, cur);
            }
            for (Direction d: Direction.values()) {
                Position next = d.deltaPosition().add(cur);
                if (parent.containsKey(next) || !ctx.isInside(next) || !passable.test(next)) continue;
                parent.put(next, cur);
                queue.add(next);
            }
        }
        return Collections.emptyList();
    }

    /**
     * Semua tile yang bisa dicapai dari {@code from} (tidak termasuk from), urut dari yang terdekat.
     * Dipakai untuk mencari tile kosong terdekat (spawn Hatchling, tempat mendarat).
     */
    public static List<Position> reachable(Position from, Predicate<Position> passable, EnemyContext ctx, int maxDistance) {
        List<Position> result = new ArrayList<>();
        Map<Position, Integer> dist = new HashMap<>();
        Queue<Position> queue = new ArrayDeque<>();
        Position start = copy(from);
        dist.put(start, 0);
        queue.add(start);
        while (!queue.isEmpty()) {
            Position cur = queue.poll();
            int d = dist.get(cur);
            if (d > 0) result.add(cur);
            if (d >= maxDistance) continue;
            for (Direction dir: Direction.values()) {
                Position next = dir.deltaPosition().add(cur);
                if (dist.containsKey(next) || !ctx.isInside(next) || !passable.test(next)) continue;
                dist.put(next, d + 1);
                queue.add(next);
            }
        }
        return result;
    }

    /** Arah dari satu tile ke tile tetangganya, null kalau tidak bertetangga. */
    public static Direction directionBetween(Position from, Position to) {
        for (Direction d: Direction.values()) {
            if (d.deltaPosition().add(from).equals(to)) return d;
        }
        return null;
    }

    private static List<Position> rebuild(Map<Position, Position> parent, Position start, Position end) {
        List<Position> path = new ArrayList<>();
        Position cur = end;
        while (!cur.equals(start)) {
            path.add(cur);
            cur = parent.get(cur);
        }
        Collections.reverse(path);
        return path;
    }

    private static Position copy(Position p) {
        return new Position(p.getRow(), p.getCol());
    }
}
