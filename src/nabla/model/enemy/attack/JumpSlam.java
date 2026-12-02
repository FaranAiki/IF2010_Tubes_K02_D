package nabla.model.enemy.attack;

import nabla.model.enemy.BossEnemy;
import nabla.model.enemy.EnemyContext;
import nabla.model.enemy.movement.Pathfinder;
import nabla.util.Position;

import java.util.List;
import java.util.Set;

/**
 * Jump Slam sebagai serangan lompat Mantis (F05.3.5).
 * <p>
 * Melompat ke tile target (posisi player saat warning dimulai), lalu menghantam area 3 × 3 yang berpusat di tempat mendarat.
 * Fase 2: area 5 × 5. Mantis rentan setelah serangan ini.
 * <p>
 * Kalau tile target ga bisa ditempati boss (ada bomb/enemy), Mantis mendarat di tile kosong terdekat.
 * Area hantaman tetap berpusat di tempat mendarat.
 */
public class JumpSlam extends BossAttack {
    private static final int LANDING_SEARCH = 3;

    @Override
    public String getName() {
        return "Jump Slam";
    }

    @Override
    public boolean makesBossVulnerable() {
        return true;
    }

    @Override
    public AttackPlan plan(BossEnemy boss, EnemyContext ctx, int phase) {
        Position target = playerPosition(boss, ctx);
        Position landing = findLanding(boss, target, ctx);
        int radius = phase >= 2 ? 2 : 1;
        Set<Position> tiles = squareArea(landing, radius, ctx);
        return new AttackPlan(this, facing(boss.getPosition(), target, boss.getDirection()),
                target, tiles, tiles, List.of(landing));
    }

    @Override
    public void onActivate(BossEnemy boss, AttackPlan plan, EnemyContext ctx) {
        Position landing = plan.route().get(0);
        if (landing.equals(boss.getPosition()) || ctx.isWalkable(landing, boss)) {
            boss.moveTo(landing);
        }
    }

    private Position findLanding(BossEnemy boss, Position target, EnemyContext ctx) {
        if (ctx.isWalkable(target, boss)) return target;
        for (Position p: Pathfinder.reachable(target, ctx::isStaticWalkable, ctx, LANDING_SEARCH)) {
            if (ctx.isWalkable(p, boss)) return p;
        }
        Position here = boss.getPosition();
        return new Position(here.getRow(), here.getCol());
    }
}
