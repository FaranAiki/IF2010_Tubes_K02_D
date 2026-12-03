package nabla.model.enemy.attack;

import nabla.model.enemy.BossEnemy;
import nabla.model.enemy.EnemyContext;
import nabla.model.enemy.movement.Pathfinder;
import nabla.util.Direction;
import nabla.util.Position;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Wall Crawl sebagai serangan Mantis yang menyusuri dinding arena (F05.3.5).
 * <p>
 * Mantis bergerak cepat ke tujuan dalam 1 detik lewat jalur dekat dinding. Ga kasih damage selama bergerak,
 * tapi kontak balik berbahaya setelah sampai tujuan. Fase 2: langsung lanjut Scythe Swipe ke arah player.
 * <p>
 * "Dekat dinding" = tile yang bertetangga dengan Indestructible Block atau batas map.
 * Jalur dicari BFS lewat tile dekat dinding dulu, kalau ga ada baru BFS biasa.
 */
public class WallCrawl extends BossAttack {
    public static final int MIN_DISTANCE = 3;
    public static final int MAX_ROUTE = 12;

    private final BossAttack phase2FollowUp;

    /** @param phase2FollowUp serangan lanjutan di fase 2 (Scythe Swipe milik boss yang sama) */
    public WallCrawl(BossAttack phase2FollowUp) {
        this.phase2FollowUp = phase2FollowUp;
    }

    @Override
    public String getName() {
        return "Wall Crawl";
    }

    @Override
    public boolean makesBossVulnerable() {
        return false;
    }

    @Override
    public boolean suppressesContactDamage() {
        return true;
    }

    @Override
    public BossAttack followUp(int phase) {
        return phase >= 2 ? phase2FollowUp : null;
    }

    @Override
    public AttackPlan plan(BossEnemy boss, EnemyContext ctx, int phase) {
        Position from = boss.getPosition();
        List<Position> candidates = new ArrayList<>();
        for (Position p: Pathfinder.reachable(from, q -> ctx.isWalkable(q, boss), ctx, MAX_ROUTE)) {
            if (isNearWall(p, ctx) && from.distanceTo(p) >= MIN_DISTANCE) {
                candidates.add(p);
            }
        }
        if (candidates.isEmpty()) {
            /* tidak ada tujuan, Mantis diam di tempat selama durasi serangan */
            Position here = new Position(from.getRow(), from.getCol());
            return new AttackPlan(this, boss.getDirection(), here, Set.of(), Set.of(here), List.of());
        }

        Position dest = candidates.get(boss.getRandom().nextInt(candidates.size()));
        List<Position> route = Pathfinder.findPath(from, dest,
                q -> isNearWall(q, ctx) && ctx.isWalkable(q, boss), ctx);
        if (route.isEmpty()) {
            route = Pathfinder.findPath(from, dest, q -> ctx.isWalkable(q, boss), ctx);
        }
        Direction dir = route.isEmpty() ? boss.getDirection() : Pathfinder.directionBetween(from, route.get(0));
        return new AttackPlan(this, dir, dest, Set.of(), Set.of(dest), route);
    }

    /** Majukan Mantis di sepanjang jalur sesuai progress (0..1), berhenti kalau terhalang. */
    @Override
    public void onActiveTick(BossEnemy boss, AttackPlan plan, EnemyContext ctx, double progress) {
        List<Position> route = plan.route();
        if (route.isEmpty()) return;
        int goal = Math.min(route.size() - 1, (int) Math.floor(progress * route.size()));
        int current = route.indexOf(boss.getPosition());
        for (int i = current + 1; i <= goal; i++) {
            Position next = route.get(i);
            if (!ctx.isWalkable(next, boss)) return;
            boss.moveTo(next);
        }
    }

    private static boolean isNearWall(Position p, EnemyContext ctx) {
        for (Direction d: Direction.values()) {
            if (ctx.isWall(d.deltaPosition().add(p))) return true;
        }
        return false;
    }
}
