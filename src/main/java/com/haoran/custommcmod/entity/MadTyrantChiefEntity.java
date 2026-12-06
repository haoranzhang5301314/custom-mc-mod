package com.haoran.custommcmod.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import com.haoran.custommcmod.config.ModConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class MadTyrantChiefEntity extends PathfinderMob implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.mad_tyrant_chief.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.mad_tyrant_chief.walk");
    private static final RawAnimation PHASE_SHIFT = RawAnimation.begin().thenPlay("animation.mad_tyrant_chief.phase_shift");
    private static final RawAnimation PULSE_CAST = RawAnimation.begin().thenPlay("animation.mad_tyrant_chief.pulse_cast");
    private static final RawAnimation STAGGER = RawAnimation.begin().thenPlay("animation.mad_tyrant_chief.stagger");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlay("animation.mad_tyrant_chief.death");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private MeleeAttackGoal meleeAttackGoal;
    private LookAtPlayerGoal lookAtPlayerGoal;
    private int phase = 1;
    private int pulseCooldown = 0;

    public MadTyrantChiefEntity(EntityType<? extends MadTyrantChiefEntity> type, Level level) {
        super(type, level);
        this.xpReward = ModConfig.bossExperienceReward;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, ModConfig.bossHealth)
                .add(Attributes.MOVEMENT_SPEED, ModConfig.bossMovementSpeed)
                .add(Attributes.ATTACK_DAMAGE, ModConfig.bossMeleeDamage)
                .add(Attributes.FOLLOW_RANGE, ModConfig.bossFollowRange)
                .add(Attributes.KNOCKBACK_RESISTANCE, ModConfig.bossKnockbackResistance);
    }

    @Override
    protected void registerGoals() {
        refreshConfigurableGoals();
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Replaces config-driven goals so /custommcmod reload also affects existing nearby Bosses. */
    private void refreshConfigurableGoals() {
        if (this.meleeAttackGoal != null) {
            this.goalSelector.removeGoal(this.meleeAttackGoal);
        }
        if (this.lookAtPlayerGoal != null) {
            this.goalSelector.removeGoal(this.lookAtPlayerGoal);
        }

        this.meleeAttackGoal = new MeleeAttackGoal(this, ModConfig.meleeGoalSpeed, true);
        this.lookAtPlayerGoal = new LookAtPlayerGoal(this, Player.class, (float)ModConfig.lookAtPlayerRange);
        this.goalSelector.addGoal(1, this.meleeAttackGoal);
        this.goalSelector.addGoal(2, this.lookAtPlayerGoal);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide() || !(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        updatePhase();

        // Phase one is melee-focused; pulse cooldowns only run in phases two and three.
        if (phase < 2) {
            pulseCooldown = 0;
            return;
        }

        if (pulseCooldown > 0) {
            pulseCooldown--;
        } else if (this.getTarget() instanceof Player target
                && target.distanceToSqr(this) <= getPulseRadius() * getPulseRadius()) {
            performPulse(serverLevel);
            pulseCooldown = phase == 3
                    ? ModConfig.phaseThreePulseCooldown
                    : ModConfig.phaseTwoPulseCooldown;
        }
    }

    private void updatePhase() {
        double healthRatio = this.getHealth() / this.getMaxHealth();
        int nextPhase = healthRatio <= ModConfig.phaseThreeHealthThreshold
                ? 3
                : healthRatio <= ModConfig.phaseTwoHealthThreshold ? 2 : 1;

        // Phase transitions are one-way: config reloads and transition healing never lower phase.
        if (nextPhase <= phase) {
            return;
        }

        phase = nextPhase;
        this.triggerAnim("movement", "phase_shift");
        applyPhaseAttributes();

        float healAmount = (float)Math.min(
                ModConfig.phaseTransitionHealCap,
                this.getMaxHealth() * ModConfig.phaseTransitionHealPercent);
        this.heal(healAmount);
        pulseCooldown = ModConfig.phaseTransitionPulseDelayTicks;
    }

    private void applyPhaseAttributes() {
        double damageMultiplier = phase == 3
                ? ModConfig.phaseThreeMeleeDamageMultiplier
                : phase == 2 ? ModConfig.phaseTwoMeleeDamageMultiplier : 1.0;
        double speedMultiplier = phase == 3
                ? ModConfig.phaseThreeMovementSpeedMultiplier
                : phase == 2 ? ModConfig.phaseTwoMovementSpeedMultiplier : 1.0;

        AttributeInstance attackDamage = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attackDamage != null) {
            attackDamage.setBaseValue(ModConfig.bossMeleeDamage * damageMultiplier);
        }

        AttributeInstance movementSpeed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (movementSpeed != null) {
            movementSpeed.setBaseValue(ModConfig.bossMovementSpeed * speedMultiplier);
        }
    }

    /** Sets the phase immediately after a command-created entity is constructed. */
    public void setInitialPhase(int initialPhase) {
        this.phase = Math.max(1, Math.min(3, initialPhase));
        applyPhaseAttributes();
        this.pulseCooldown = this.phase == 1 ? 0 : ModConfig.phaseTransitionPulseDelayTicks;
    }

    /** Reapplies all reloadable settings while preserving the Boss' health percentage. */
    public void refreshConfig() {
        double oldMaxHealth = this.getMaxHealth();
        double healthRatio = oldMaxHealth > 0.0 ? this.getHealth() / oldMaxHealth : 1.0;

        setAttributeBaseValue(Attributes.MAX_HEALTH, ModConfig.bossHealth);
        setAttributeBaseValue(Attributes.FOLLOW_RANGE, ModConfig.bossFollowRange);
        setAttributeBaseValue(Attributes.KNOCKBACK_RESISTANCE, ModConfig.bossKnockbackResistance);

        double newMaxHealth = this.getMaxHealth();
        this.setHealth((float)Math.max(1.0, Math.min(newMaxHealth, healthRatio * newMaxHealth)));
        this.xpReward = ModConfig.bossExperienceReward;
        applyPhaseAttributes();
        refreshConfigurableGoals();

        if (this.phase >= 2) {
            int configuredCooldown = this.phase == 3
                    ? ModConfig.phaseThreePulseCooldown
                    : ModConfig.phaseTwoPulseCooldown;
            this.pulseCooldown = Math.min(
                    this.pulseCooldown,
                    Math.min(configuredCooldown, ModConfig.phaseTransitionPulseDelayTicks));
        }
    }

    private void setAttributeBaseValue(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                                       double value) {
        AttributeInstance instance = this.getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    private double getPulseRadius() {
        return phase == 3 ? ModConfig.phaseThreePulseRadius : ModConfig.phaseTwoPulseRadius;
    }

    /** A purely in-game shockwave; its radius and damage are configurable. */
    private void performPulse(ServerLevel serverLevel) {
        this.triggerAnim("movement", "pulse_cast");
        double radius = getPulseRadius();
        double radiusSquared = radius * radius;
        float damage = (float)(phase == 3
                ? ModConfig.phaseThreePulseDamage
                : ModConfig.phaseTwoPulseDamage);

        for (Player player : serverLevel.getEntitiesOfClass(
                Player.class, this.getBoundingBox().inflate(radius))) {
            if (player.isAlive() && !player.isSpectator()
                    && player.distanceToSqr(this) <= radiusSquared) {
                player.hurtServer(serverLevel, this.damageSources().magic(), damage);
            }
        }
    }

    public int getPhase() {
        return phase;
    }

    /** Starts a short visual response after non-fatal server-side damage. */
    public void playStaggerAnimation() {
        if (!this.level().isClientSide()) {
            this.triggerAnim("movement", "stagger");
        }
    }

    /** Starts the final visual response when the server reports this Boss died. */
    public void playDeathAnimation() {
        if (!this.level().isClientSide()) {
            this.triggerAnim("movement", "death");
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("movement", 5, state ->
                state.isMoving() ? state.setAndContinue(WALK) : state.setAndContinue(IDLE))
                .triggerableAnim("phase_shift", PHASE_SHIFT)
                .triggerableAnim("pulse_cast", PULSE_CAST)
                .triggerableAnim("stagger", STAGGER)
                .triggerableAnim("death", DEATH));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
