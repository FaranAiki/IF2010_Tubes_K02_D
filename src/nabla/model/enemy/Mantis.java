package nabla.model.enemy;

import nabla.model.enemy.attack.BossAttack;
import nabla.model.enemy.attack.JumpSlam;
import nabla.model.enemy.attack.ScytheSwipe;
import nabla.model.enemy.attack.Spiderling;
import nabla.model.enemy.attack.WallCrawl;
import nabla.util.Position;

import java.util.List;
import java.util.Random;

/**
 * Mantis sebagai boss White Glacier (F05.3.5).
 * <p>
 * Health 8, rentan setelah Scythe Swipe atau Jump Slam. Keempat serangan dipakai di kedua
 * fase, perubahan fase 2 (area lebih besar, Hatchling lebih banyak, Wall Crawl lanjut ke
 * Scythe Swipe) diatur tiap kelas serangan lewat nomor fase.
 */
public class Mantis extends BossEnemy {
    public static final int MAX_HEALTH = 8;
    public static final int SCORE = 500;

    private final List<BossAttack> attacks;

    public Mantis(Position position, Random random) {
        super(position, MAX_HEALTH, SCORE, random);
        ScytheSwipe scythe = new ScytheSwipe();
        this.attacks = List.of(scythe, new JumpSlam(), new Spiderling(), new WallCrawl(scythe));
    }

    @Override
    public String getName() {
        return "Mantis";
    }

    @Override
    protected List<BossAttack> attacksForPhase(int phase) {
        return attacks;
    }
}
