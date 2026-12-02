package nabla.model.powerup;

import nabla.model.Player;
import nabla.type.PowerUpType;
import nabla.util.Position;

/**
 * Power-Up yang menambah jangkauan ledakan.
 */
public class FireUpPowerUp extends PowerUp {

    public FireUpPowerUp(Position position) {
        super(PowerUpType.FIRE_UP, position);
    }

    @Override
    protected void apply(Player player) {
        player.addBlastRange();
    }
}
