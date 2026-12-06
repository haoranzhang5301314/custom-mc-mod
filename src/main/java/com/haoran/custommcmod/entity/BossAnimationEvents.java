package com.haoran.custommcmod.entity;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;

/**
 * Connects server-side damage and death events to the Boss' GeckoLib animations.
 */
public final class BossAnimationEvents {
    private BossAnimationEvents() {}

    public static void register() {
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamageTaken, damageTaken, blocked) -> {
            if (entity instanceof MadTyrantChiefEntity boss && damageTaken > 0.0f) {
                boss.playStaggerAnimation();
            }
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof MadTyrantChiefEntity boss) {
                boss.playDeathAnimation();
            }
        });
    }
}
