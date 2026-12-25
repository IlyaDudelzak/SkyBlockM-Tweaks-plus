package despairscent.skyblockm.tweaks.features.jetpack;

import despairscent.skyblockm.tweaks.mixininner.IPlayerEntityJetpackAccess;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerAbilities;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.PlayerAbilitiesS2CPacket;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import static despairscent.skyblockm.tweaks.ModUtils.CLIENT;
import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

public final class CustomJetpackModule {

    public static final float VANILLA_FLY_SPEED = 0.05f;
    public static final double MIN_SPEED = 0.1;
    public static final double MAX_SPEED = 5.0;

    private static final int JUMP_ENGAGE_HOLD_TICKS = 4;
    private static final double BASE_MAX_UP_SPEED = 0.42;
    private static final double MAX_VERTICAL_SPEED_CAP = 1.8;
    private static final double BASE_UP_ACCEL = 0.085;
    private static final double BASE_RECOVERY_ACCEL = 0.14;
    private static final double HOVER_VERTICAL_DAMPING = 0.60;
    private static final double BASE_SNEAK_DESCENT_ACCEL = 0.10;
    private static final double BASE_MAX_SNEAK_DESCENT_SPEED = 0.55;
    private static final double COAST_GRAVITY = 0.055;
    private static final double COAST_TERMINAL_VELOCITY = -0.42;
    private static final double COAST_HORIZONTAL_FACTOR = 0.85;

    private static boolean hasServerFlySpeed = false;
    private static float lastServerFlySpeed = VANILLA_FLY_SPEED;
    private static boolean flySpeedOverridden = false;

    private static boolean jetpackEngaged = false;
    private static int jumpHoldTicks = 0;
    private static double preTickVelocityY = 0.0;
    private static double pendingTravelY = Double.NaN;

    private CustomJetpackModule() {
    }

    public static boolean isFeatureEnabled() {
        return CONFIG != null && CONFIG.customJetpack != null && CONFIG.customJetpack.enabled;
    }

    public static boolean isCreateJetpackModeEnabled() {
        return isFeatureEnabled() && CONFIG.customJetpack.createJetpackMode;
    }

    public static boolean isAirMiningFixEnabled() {
        return isFeatureEnabled() && CONFIG.customJetpack.fixAirMining;
    }

    public static boolean shouldFixAirMining(PlayerEntity player) {
        if (!isAirMiningFixEnabled() || player == null) {
            return false;
        }
        if (player.isSpectator() || player.hasVehicle()) {
            return false;
        }
        PlayerAbilities abilities = player.getAbilities();
        return abilities.allowFlying && abilities.flying;
    }

    public static double getConfiguredSpeed() {
        if (CONFIG == null || CONFIG.customJetpack == null) {
            return 1.0;
        }
        return clampSpeed(CONFIG.customJetpack.speed);
    }

    public static double clampSpeed(double speed) {
        if (Double.isNaN(speed) || Double.isInfinite(speed)) {
            return 1.0;
        }
        return MathHelper.clamp(speed, MIN_SPEED, MAX_SPEED);
    }

    public static boolean canUseCustomJetpack(ClientPlayerEntity player) {
        if (!isFeatureEnabled() || player == null) {
            return false;
        }
        if (player.isSpectator() || player.hasVehicle()) {
            return false;
        }
        return player.getAbilities().allowFlying;
    }

    public static boolean isCreateJetpackModeActive(ClientPlayerEntity player) {
        if (!isCreateJetpackModeEnabled() || !canUseCustomJetpack(player)) {
            return false;
        }
        if (isGliding(player)) {
            return false;
        }
        if (CLIENT != null && CLIENT.interactionManager != null && CLIENT.interactionManager.isFlyingLocked()) {
            return false;
        }
        return true;
    }

    public static void onServerAbilitiesUpdate(PlayerAbilitiesS2CPacket packet) {
        if (packet == null) {
            return;
        }
        lastServerFlySpeed = packet.getFlySpeed();
        hasServerFlySpeed = true;

        ClientPlayerEntity player = CLIENT != null ? CLIENT.player : null;
        if (!packet.allowFlying() || player == null || !canUseCustomJetpack(player)) {
            resetFlightState();
            flySpeedOverridden = false;
            return;
        }

        applyFlySpeed(player, VANILLA_FLY_SPEED * (float) getConfiguredSpeed());
    }

    public static void onConfigChanged(MinecraftClient client) {
        ClientPlayerEntity player = client != null ? client.player : null;
        if (player == null) {
            resetFlightState();
            return;
        }
        if (!canUseCustomJetpack(player)) {
            restoreServerFlySpeed(player);
            resetFlightState();
            return;
        }
        applyFlySpeed(player, VANILLA_FLY_SPEED * (float) getConfiguredSpeed());
        if (!isCreateJetpackModeEnabled()) {
            resetFlightState();
        }
    }

    public static void resetState() {
        hasServerFlySpeed = false;
        lastServerFlySpeed = VANILLA_FLY_SPEED;
        flySpeedOverridden = false;
        resetFlightState();
    }

    private static void resetFlightState() {
        jetpackEngaged = false;
        jumpHoldTicks = 0;
        preTickVelocityY = 0.0;
        pendingTravelY = Double.NaN;
    }

    public static void onTickMovementHead(ClientPlayerEntity player) {
        pendingTravelY = Double.NaN;

        if (!canUseCustomJetpack(player)) {
            restoreServerFlySpeed(player);
            resetFlightState();
            return;
        }

        if (!hasServerFlySpeed) {
            lastServerFlySpeed = player.getAbilities().getFlySpeed();
            hasServerFlySpeed = true;
        }

        if (!isCreateJetpackModeActive(player)) {
            applyFlySpeed(player, VANILLA_FLY_SPEED * (float) getConfiguredSpeed());
            resetFlightState();
            return;
        }

        // Prevent vanilla double-tap Space from toggling creative flight while in Create jetpack mode
        ((IPlayerEntityJetpackAccess) player).skyblockm$resetAbilityResyncCountdown();
        preTickVelocityY = player.getVelocity().y;
    }

    public static void onPreSuperTickMovement(ClientPlayerEntity player) {
        if (!isCreateJetpackModeActive(player)) {
            return;
        }

        PlayerAbilities abilities = player.getAbilities();
        boolean jumping = isJumping(player);
        boolean sneaking = isSneaking(player);

        if (jumping) {
            jumpHoldTicks++;
        } else {
            jumpHoldTicks = 0;
        }

        boolean inDeepWater = player.isSubmergedInWater() || (player.isSwimming() && player.isTouchingWater());
        if (inDeepWater && !jetpackEngaged) {
            if (abilities.flying) {
                jetpackEngaged = true;
            } else {
                return;
            }
        }

        boolean onGround = player.isOnGround();
        boolean climbing = player.isClimbing();

        // Sync if player entered Create jetpack mode while already mid-air flying
        if (!onGround && abilities.flying) {
            jetpackEngaged = true;
        }

        // Engage jetpack when holding jump in the air (after normal jump arc or immediately when falling)
        if (!jetpackEngaged && !onGround && !climbing && jumping) {
            if (jumpHoldTicks >= JUMP_ENGAGE_HOLD_TICKS || preTickVelocityY <= 0.15) {
                jetpackEngaged = true;
                if (!abilities.flying) {
                    abilities.flying = true;
                    player.sendAbilitiesUpdate();
                }
            }
        }

        if (!jetpackEngaged || !abilities.flying) {
            applyFlySpeed(player, VANILLA_FLY_SPEED * (float) getConfiguredSpeed());
            return;
        }

        double speed = getConfiguredSpeed();
        double accelScale = MathHelper.clamp(speed, 0.4, 2.5);
        double newVy;

        if (jumping && sneaking) {
            // Hover / altitude hold
            newVy = preTickVelocityY * HOVER_VERTICAL_DAMPING;
            if (Math.abs(newVy) < 0.01) {
                newVy = 0.0;
            }
            applyFlySpeed(player, VANILLA_FLY_SPEED * (float) speed);
        } else if (jumping) {
            // Smooth upward jetpack thrust (Create: Stuff 'n Additions style)
            double maxUpSpeed = Math.min(BASE_MAX_UP_SPEED * speed, MAX_VERTICAL_SPEED_CAP);
            double upAccel = (preTickVelocityY < 0.0 ? BASE_RECOVERY_ACCEL : BASE_UP_ACCEL) * accelScale;
            newVy = Math.min(preTickVelocityY + upAccel, maxUpSpeed);
            applyFlySpeed(player, VANILLA_FLY_SPEED * (float) speed);
        } else if (sneaking) {
            // Controlled faster descent
            double maxDownSpeed = Math.min(BASE_MAX_SNEAK_DESCENT_SPEED * Math.max(0.6, speed), MAX_VERTICAL_SPEED_CAP);
            double downAccel = BASE_SNEAK_DESCENT_ACCEL * Math.max(0.5, accelScale);
            newVy = Math.max(preTickVelocityY - downAccel, -maxDownSpeed);
            applyFlySpeed(player, VANILLA_FLY_SPEED * (float) (speed * COAST_HORIZONTAL_FACTOR));
        } else {
            // Smooth gravity arc when Space is released (no sticky creative hover)
            newVy = Math.max(preTickVelocityY - COAST_GRAVITY, COAST_TERMINAL_VELOCITY);
            applyFlySpeed(player, VANILLA_FLY_SPEED * (float) (speed * COAST_HORIZONTAL_FACTOR));
        }

        Vec3d vel = player.getVelocity();
        player.setVelocity(vel.x, newVy, vel.z);
        pendingTravelY = newVy;
    }

    public static void onAfterPlayerTravel(ClientPlayerEntity player) {
        if (Double.isNaN(pendingTravelY)) {
            return;
        }
        double targetY = pendingTravelY;
        pendingTravelY = Double.NaN;

        if (!isCreateJetpackModeActive(player) || !player.getAbilities().flying) {
            return;
        }

        Vec3d vel = player.getVelocity();
        double finalY = player.verticalCollision ? 0.0 : targetY;
        player.setVelocity(vel.x, finalY, vel.z);
    }

    public static void onPostTickMovement(ClientPlayerEntity player) {
        pendingTravelY = Double.NaN;
        if (player == null) {
            return;
        }
        if (!player.getAbilities().flying || (player.isOnGround() && !isJumping(player))) {
            jetpackEngaged = false;
        }
    }

    private static void applyFlySpeed(ClientPlayerEntity player, float targetSpeed) {
        PlayerAbilities abilities = player.getAbilities();
        if (Math.abs(abilities.getFlySpeed() - targetSpeed) > 1.0e-5f) {
            abilities.setFlySpeed(targetSpeed);
        }
        flySpeedOverridden = true;
    }

    private static void restoreServerFlySpeed(ClientPlayerEntity player) {
        if (!flySpeedOverridden || player == null) {
            return;
        }
        float restore = hasServerFlySpeed ? lastServerFlySpeed : VANILLA_FLY_SPEED;
        player.getAbilities().setFlySpeed(restore);
        flySpeedOverridden = false;
    }

    private static boolean isJumping(ClientPlayerEntity player) {
        //? if >=1.21.3 {
        return player.input.playerInput.jump();
        //?} else {
        /*return player.input.jumping;
        *///?}
    }

    private static boolean isSneaking(ClientPlayerEntity player) {
        //? if >=1.21.3 {
        return player.input.playerInput.sneak();
        //?} else {
        /*return player.input.sneaking;
        *///?}
    }

    private static boolean isGliding(ClientPlayerEntity player) {
        //? if >=1.21.3 {
        return player.isGliding();
        //?} else {
        /*return player.isFallFlying();
        *///?}
    }
}
