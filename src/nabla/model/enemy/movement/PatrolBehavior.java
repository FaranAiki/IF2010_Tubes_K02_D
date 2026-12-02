package nabla.model.enemy.movement;

import nabla.model.enemy.Enemy;
import nabla.model.enemy.EnemyContext;
import nabla.util.Direction;
import nabla.util.Position;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Patrol Behavior sebagai perilaku patrol Normal Enemy (F05.2).
 * <p>
 * Bolak-balik mengikuti titik-titik jalur (waypoint) yang sudah ditentukan saat enemy dibuat.
 * Kalau enemy keluar jalur (habis ngejar player), BFS membawanya balik ke titik berikutnya.
 */
public class PatrolBehavior implements MovementBehavior {
    private final List<Position> waypoints;
    private int index = 0;

    public PatrolBehavior(List<Position> waypoints) {
        this.waypoints = waypoints == null ? Collections.emptyList() : new ArrayList<>(waypoints);
    }

    @Override
    public Optional<Direction> nextStep(Enemy self, EnemyContext context) {
        if (waypoints.isEmpty()) return Optional.empty();

        Position here = self.getPosition();
        if (here.equals(waypoints.get(index))) {
            index = (index + 1) % waypoints.size();
        }
        Optional<Direction> step = Pathfinder.nextStep(here, waypoints.get(index), context, self);
        if (step.isEmpty()) {
            /* jalur ketutup (misal ada bomb), coba titik berikutnya di tick lain */
            index = (index + 1) % waypoints.size();
        }
        return step;
    }

    public List<Position> getWaypoints() {
        return Collections.unmodifiableList(waypoints);
    }

    /**
     * Bangun jalur patrol: bolak-balik di koridor lurus terpanjang yang melewati spawn.
     * <p>
     * Dihitung dari layout map (block dan Gate tertutup), jadi jalurnya sudah fix dari awal
     * dan berlaku untuk map pilihan maupun map maker.
     *
     * @return dua ujung koridor, atau kosong kalau spawn terkurung
     */
    public static List<Position> longestCorridor(Position spawn, EnemyContext ctx) {
        Position bestA = spawn;
        Position bestB = spawn;
        int bestLen = 0;
        Direction[][] axes = {{Direction.LEFT, Direction.RIGHT}, {Direction.UP, Direction.DOWN}};
        for (Direction[] axis: axes) {
            Position a = walkToEnd(spawn, axis[0], ctx);
            Position b = walkToEnd(spawn, axis[1], ctx);
            int len = a.distanceTo(b);
            if (len > bestLen) {
                bestLen = len;
                bestA = a;
                bestB = b;
            }
        }
        if (bestLen == 0) return Collections.emptyList();
        List<Position> route = new ArrayList<>();
        route.add(bestA);
        route.add(bestB);
        return route;
    }

    private static Position walkToEnd(Position from, Direction dir, EnemyContext ctx) {
        Position cur = new Position(from.getRow(), from.getCol());
        while (true) {
            Position next = dir.deltaPosition().add(cur);
            if (!ctx.isInside(next) || !ctx.isStaticWalkable(next)) return cur;
            cur = next;
        }
    }
}
