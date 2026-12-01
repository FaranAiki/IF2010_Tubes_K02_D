package nabla.model.powerup;

import nabla.model.Player;
import nabla.type.PowerUpType;
import nabla.util.Position;

/**
 * Power-Up yang menambah kecepatan gerak.
 */
public class SpeedUpPowerUp extends PowerUp {

    public SpeedUpPowerUp(Position position) {
        super(PowerUpType.SPEED_UP, position);
    }

    @Override
    protected void apply(Player player) {
        player.addSpeed();
    }
}
