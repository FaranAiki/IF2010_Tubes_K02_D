package nabla.ui;

/**
 * Event suara game yang bisa dipicu dari game loop / state changes.
 */
public enum SoundEvent {
    BOMB_PLACE,
    EXPLOSION_NORMAL,
    EXPLOSION_PUMPED,
    BLOCK_BREAK,
    ENEMY_HIT,
    PLAYER_HIT,
    POWERUP_PICKUP,
    BOMB_KICK,
    REMOTE_DETONATE,
    MENU_SELECT,
    GAME_OVER,
    WIN,
    BOSS_WARNING,
    SWITCH_GATE
}
