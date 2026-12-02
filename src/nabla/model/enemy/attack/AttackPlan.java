package nabla.model.enemy.attack;

import nabla.util.Direction;
import nabla.util.Position;

import java.util.List;
import java.util.Set;

/**
 * Attack Plan sebagai rencana satu serangan boss yang dikunci saat warning dimulai (F05.3.1).
 * Arah, target, dan tile yang kena tidak berubah sampai serangan selesai.
 *
 * @param attack       serangan yang dijalankan
 * @param direction    arah hadap boss
 * @param target       tile target (posisi player, tile di depan boss, titik mendarat, atau tujuan)
 * @param damageTiles  tile yang kena damage saat serangan aktif
 * @param warningTiles tile yang ditandai selama warning (sprite warning_tile)
 * @param route        titik tambahan: titik mendarat, titik spawn, atau jalur perpindahan
 */
public record AttackPlan(BossAttack attack, Direction direction, Position target,
                         Set<Position> damageTiles, Set<Position> warningTiles, List<Position> route) {

    public AttackPlan {
        damageTiles = Set.copyOf(damageTiles);
        warningTiles = Set.copyOf(warningTiles);
        route = List.copyOf(route);
    }

    /** Serangan area biasa: tile warning = tile damage, tanpa jalur. */
    public static AttackPlan area(BossAttack attack, Direction direction, Position target, Set<Position> tiles) {
        return new AttackPlan(attack, direction, target, tiles, tiles, List.of());
    }
}
