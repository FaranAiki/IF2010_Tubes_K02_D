package nabla.model.powerup;

import nabla.model.Player;
import nabla.type.PowerUpType;
import nabla.util.Position;

/**
 * Power-Up yang membuka kemampuan Remote Bomb.
 */
public class RemoteDetonatorPowerUp extends PowerUp {

    public RemoteDetonatorPowerUp(Position position) {
        super(PowerUpType.REMOTE_DETONATOR, position);
    }

    @Override
    protected void apply(Player player) {
        player.unlockRemote();
    }
}
