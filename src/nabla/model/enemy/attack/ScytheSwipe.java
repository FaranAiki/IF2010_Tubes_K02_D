package nabla.model.enemy.attack;

import nabla.model.Player;
import nabla.model.enemy.BossEnemy;
import nabla.model.enemy.EnemyContext;
import nabla.util.Direction;
import nabla.util.Position;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Scythe Swipe sebagai serangan jarak dekat Mantis (F05.3.5).
 * <p>
 * Mengayunkan sabit ke 3 tile melebar di depan Mantis. Arah depan = arah ke player saat warning dimulai.
 * Fase 2: area jadi 3 × 2 di depan. Mantis rentan setelah serangan ini.
 */
public class ScytheSwipe extends BossAttack {
    /** Jarak maksimal (Manhattan) player agar serangan jarak dekat ini dipilih. */
    public static final int REACH = 3;

    @Override
    public String getName() {
        return "Scythe Swipe";
    }

    @Override
    public boolean makesBossVulnerable() {
        return true;
    }

    @Override
    public boolean canUse(BossEnemy boss, EnemyContext ctx) {
        Player p = ctx.getPlayer();
        return p != null && p.isActive() && boss.getPosition().distanceTo(p.getPosition()) <= REACH;
    }

    @Override
    public AttackPlan plan(BossEnemy boss, EnemyContext ctx, int phase) {
        Position origin = boss.getPosition();
        Direction front = facing(origin, playerPosition(boss, ctx), boss.getDirection());
        Direction side = front.rotateClockwise();
        int depth = phase >= 2 ? 2 : 1;

        Set<Position> tiles = new LinkedHashSet<>();
        for (int d = 1; d <= depth; d++) {
            Position row = offset(origin, front, d);
            for (int s = -1; s <= 1; s++) {
                addIfOpen(tiles, offset(row, side, s), ctx);
            }
        }
        return AttackPlan.area(this, front, offset(origin, front, 1), tiles);
    }
}
