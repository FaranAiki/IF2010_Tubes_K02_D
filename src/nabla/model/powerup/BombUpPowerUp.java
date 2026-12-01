package nabla.model.powerup;

import nabla.model.Player;
import nabla.type.PowerUpType;
import nabla.util.Position;

/**
 * Power-Up yang menambah kapasitas bom.
 */
public class BombUpPowerUp extends PowerUp {

    public BombUpPowerUp(Position position) {
        super(PowerUpType.BOMB_UP, position);
    }

    @Override
    protected void apply(Player player) {
        player.addBombCapacity();
    }
}
