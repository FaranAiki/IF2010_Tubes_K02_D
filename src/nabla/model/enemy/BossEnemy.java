package nabla.model.enemy;

import nabla.model.Entity;
import nabla.model.Player;
import nabla.model.enemy.attack.AttackPlan;
import nabla.model.enemy.attack.BossAttack;
import nabla.ui.SoundEvent;
import nabla.util.Direction;
import nabla.util.Position;
import nabla.util.RandomPicker;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Boss Enemy sebagai musuh utama pada map (F05.3).
 * <p>
 * Siklus serangan (F05.3.1) selalu sama:
 * <pre>
 * READY --pilih serangan--> WARNING (1 s) --> ACTIVE (durasi serangan) --> COOLDOWN --> READY
 * (kalau serangan punya followUp, habis ACTIVE langsung WARNING lagi tanpa COOLDOWN)
 * </pre>
 * Boss rentan 8 detik pertama setelah serangan yang
 * {@link BossAttack#makesBossVulnerable()}. Fase 2 mulai saat health tinggal setengah.
 * <ul>
 *   <li><b>Design Pattern Template Method</b> {@link #update(double)} final, siklusnya sama
 *       untuk semua boss. Subclass cukup isi {@link #attacksForPhase(int)} dan {@link #getName()}.</li>
 *   <li><b>State machine</b> tahap siklus disimpan di enum {@link State}, transisinya cuma
 *       terjadi di kelas ini.</li>
 *   <li><b>Generics</b> pemilihan serangan pakai {@code RandomPicker<BossAttack>}.</li>
 * </ul>
 */
public abstract class BossEnemy extends Enemy {

    /** Tahap siklus serangan boss. */
    public enum State { READY, WARNING, ACTIVE, COOLDOWN }

    public static final double WARNING_TIME = 1.0;
    public static final double ATTACK_COOLDOWN = 5.0;
    public static final double VULNERABLE_WINDOW = 8.0;
    private static final double EXPOSED_COOLDOWN = VULNERABLE_WINDOW + 1.0;
    /* jeda sebelum serangan pertama, biar player sempat gerak */
    public static final double FIRST_ATTACK_DELAY = 2.0;

    protected Direction direction = Direction.DOWN;
    protected int currentPhase = 1;

    private State state = State.READY;
    private double stateTimer = FIRST_ATTACK_DELAY;
    private double stateDuration = FIRST_ATTACK_DELAY;
    private AttackPlan currentPlan;
    private BossAttack lastAttack;
    private boolean vulnerableAfterAttack = false;
    /* entity yang udah kena di aktivasi serangan ini, 1 serangan maks 1 damage */
    private final Set<Entity> alreadyHit = new HashSet<>();
    private final RandomPicker<BossAttack> picker;

    protected BossEnemy(Position position, int maxHealth, int scoreValue, Random random) {
        /* speed 0: boss ga jalan sendiri, pindahnya lewat serangan (Jump Slam, Wall Crawl) */
        super(position, maxHealth, 0, scoreValue);
        this.picker = new RandomPicker<>(random);
    }

    /** Nama boss, juga dipakai renderer untuk folder sprite (boss_ + nama huruf kecil, misal boss_mantis). */
    public abstract String getName();

    /** Daftar serangan yang tersedia di fase tertentu. */
    protected abstract List<BossAttack> attacksForPhase(int phase);

    /** Hook saat masuk fase 2. */
    protected void onPhaseChange() {
    }

    /** Template Method: siklus serangan yang sama buat semua boss. */
    @Override
    public final void update(double deltaTime) {
        if (!isActive() || context == null) return;
        stateTimer -= deltaTime;

        switch (state) {
            case READY -> {
                if (stateTimer <= 0) beginWarning(chooseAttack());
            }
            case WARNING -> {
                if (stateTimer <= 0) activate();
            }
            case ACTIVE -> {
                double progress = stateDuration <= 0 ? 1.0 : Math.min(1.0, 1.0 - stateTimer / stateDuration);
                currentPlan.attack().onActiveTick(this, currentPlan, context, progress);
                hitPlayerInArea();
                if (stateTimer <= 0) finishAttack();
            }
            case COOLDOWN -> {
                if (stateTimer <= 0) setState(State.READY, 0);
            }
        }
    }

    /** Pilih acak dari serangan yang bisa dipakai, ga ngulang serangan terakhir (F05.3.1). */
    private BossAttack chooseAttack() {
        List<BossAttack> all = attacksForPhase(currentPhase);
        List<BossAttack> usable = all.stream().filter(a -> a.canUse(this, context)).toList();
        return picker.pickExcluding(usable.isEmpty() ? all : usable, lastAttack);
    }

    /** Arah dan target dikunci saat warning dimulai (F05.3.1). */
    private void beginWarning(BossAttack attack) {
        currentPlan = attack.plan(this, context, currentPhase);
        if (currentPlan.direction() != null) {
            direction = currentPlan.direction();
        }
        setState(State.WARNING, WARNING_TIME);
        context.emit(SoundEvent.BOSS_WARNING);
    }

    /** Serangan aktif selama durasinya (F05.3.1). */
    private void activate() {
        BossAttack attack = currentPlan.attack();
        setState(State.ACTIVE, attack.getDuration(currentPhase));
        alreadyHit.clear();
        attack.onActivate(this, currentPlan, context);
        hitPlayerInArea();
    }

    /** Serangan selesai: lanjut followUp kalau ada, kalau ga masuk COOLDOWN (F05.3.1). */
    private void finishAttack() {
        BossAttack done = currentPlan.attack();
        lastAttack = done;
        BossAttack next = done.followUp(currentPhase);
        if (next != null) {
            beginWarning(next);
            return;
        }
        vulnerableAfterAttack = done.makesBossVulnerable();
        currentPlan = null;
        setState(State.COOLDOWN, vulnerableAfterAttack ? EXPOSED_COOLDOWN : ATTACK_COOLDOWN);
    }

    /** Player di area serangan aktif kehilangan 1 nyawa, maksimal sekali per aktivasi. */
    private void hitPlayerInArea() {
        Player player = context.getPlayer();
        if (player == null || !player.isActive() || alreadyHit.contains(player)) return;
        if (currentPlan.damageTiles().contains(player.getPosition()) && player.takeDamage()) {
            alreadyHit.add(player);
            context.emit(SoundEvent.PLAYER_HIT);
        }
    }

    private void setState(State next, double duration) {
        state = next;
        stateTimer = duration;
        stateDuration = duration;
    }

    /** Rentan 8 detik pertama cooldown, setelah serangan tertentu (F05.3.1). */
    public boolean isVulnerable() {
        return isActive() && state == State.COOLDOWN && vulnerableAfterAttack
                && (stateDuration - stateTimer) < VULNERABLE_WINDOW;
    }

    /** Time remaining to land a hit after an attack that exposes the boss. */
    public double getVulnerableTimeRemaining() {
        return isVulnerable() ? stateTimer - (stateDuration - VULNERABLE_WINDOW) : 0;
    }

    @Override
    public boolean canBeDamaged() {
        return isVulnerable();
    }

    /** Masuk fase 2 saat health tinggal setengah (F05.3.1). */
    @Override
    protected void onDamaged() {
        if (isActive() && currentPhase == 1 && health.getCurrent() <= health.getMax() / 2) {
            currentPhase = 2;
            onPhaseChange();
        }
    }

    @Override
    public boolean dealsContactDamage() {
        boolean harmlessMove = state == State.ACTIVE && currentPlan != null
                && currentPlan.attack().suppressesContactDamage();
        return isActive() && !harmlessMove;
    }

    /** Tile yang ditandai saat WARNING (digambar pakai sprite warning_tile). */
    public Set<Position> getWarningTiles() {
        return state == State.WARNING && currentPlan != null ? currentPlan.warningTiles() : Set.of();
    }

    /** Tile yang sedang memberi damage (hanya saat ACTIVE). */
    public Set<Position> getActiveAttackTiles() {
        return state == State.ACTIVE && currentPlan != null ? currentPlan.damageTiles() : Set.of();
    }

    /** Nama serangan yang sedang warning/aktif, null kalau tidak ada. */
    public String getCurrentAttackName() {
        return currentPlan != null && (state == State.WARNING || state == State.ACTIVE)
                ? currentPlan.attack().getName() : null;
    }

    public State getState() { return state; }
    public int getCurrentPhase() { return currentPhase; }
    public Direction getDirection() { return direction; }
    public Random getRandom() { return picker.getRandom(); }
}
