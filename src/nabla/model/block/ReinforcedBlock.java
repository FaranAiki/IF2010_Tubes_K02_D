package nabla.model.block;

import nabla.type.BombType;
import nabla.type.BlockType;
import nabla.util.Position;

/**
 * Reinforced Block hanya bisa dihancurkan oleh Explosion dari Pumped Bomb (F04.2.3).
 * <p>
 * Explosion dari bomb jenis lain berhenti pada block ini tanpa menghancurkannya (F03.2.10).
 */
public class ReinforcedBlock extends Block {
    public ReinforcedBlock(Position position) {
        super(BlockType.REINFORCED, position);
    }

    @Override
    public boolean isDestructibleByBombType(BombType bombType) {
        /* Hancur hanya jika ledakan berasal dari Pumped Bomb */
        return bombType == BombType.PUMPED;
    }

    @Override
    public void destroy() {
        deactivate();
    }
}
