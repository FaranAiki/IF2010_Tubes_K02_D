package nabla.model.enemy.attack;

import nabla.model.enemy.BossEnemy;
import nabla.model.enemy.EnemyContext;
import nabla.model.enemy.EnemyFactory;
import nabla.model.enemy.movement.Pathfinder;
import nabla.util.Direction;
import nabla.util.Position;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Spiderling sebagai serangan Mantis yang memanggil Hatchling (F05.3.5).
 * <p>
 * Memanggil 3 Hatchling di tile kosong dekat Mantis, fase 2 jadi 4. Serangan ini ga bikin Mantis rentan.
 * Tile spawn ditandai warning biar player tahu Hatchling bakal muncul di mana.
 * Cuma dipilih kalau Hatchling yang masih hidup kurang dari {@link #MAX_ACTIVE}, biar map ga makin penuh.
 * Ini syarat buat milih serangan, bukan batas total: sekali pakai tetap spawn 3 (fase 1) atau 4 (fase 2).
 */
public class Spiderling extends BossAttack {
    public static final int COUNT_PHASE_1 = 3;
    public static final int COUNT_PHASE_2 = 4;
    public static final int MAX_ACTIVE = 4;
    private static final int SEARCH_RADIUS = 4;

    @Override
    public String getName() {
        return "Spiderling";
    }

    @Override
    public boolean makesBossVulnerable() {
        return false;
    }

    @Override
    public boolean canUse(BossEnemy boss, EnemyContext ctx) {
        return ctx.countActiveHatchlings() < MAX_ACTIVE;
    }

    @Override
    public AttackPlan plan(BossEnemy boss, EnemyContext ctx, int phase) {
        int count = phase >= 2 ? COUNT_PHASE_2 : COUNT_PHASE_1;
        Position player = playerPosition(boss, ctx);

        List<Position> spawns = new ArrayList<>();
        for (Position p: Pathfinder.reachable(boss.getPosition(), ctx::isStaticWalkable, ctx, SEARCH_RADIUS)) {
            if (spawns.size() >= count) break;
            if (!p.equals(player) && ctx.isWalkable(p, null)) {
                spawns.add(p);
            }
        }
        Set<Position> warning = new LinkedHashSet<>(spawns);
        Direction dir = facing(boss.getPosition(), player, boss.getDirection());
        return new AttackPlan(this, dir, player, Set.of(), warning, spawns);
    }

    @Override
    public void onActivate(BossEnemy boss, AttackPlan plan, EnemyContext ctx) {
        Position player = playerPosition(boss, ctx);
        for (Position p: plan.route()) {
            /* cek ulang, bisa aja tile-nya udah keisi bomb atau player selama warning */
            if (!p.equals(player) && ctx.isWalkable(p, null)) {
                ctx.spawnEnemy(EnemyFactory.createHatchling(p, ctx));
            }
        }
    }
}
