package despairscent.skyblockm.tweaks.features.jetpack;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.mixininner.IPlayerEntityJetpackAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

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
    private static final int AIR_MINING_SAFE_FLYING_TICKS = 6;
    private static final double AIR_MINING_MAX_FALL_VELOCITY = -0.15;

    private static boolean hasServerFlySpeed = false;
    private static float lastServerFlySpeed = VANILLA_FLY_SPEED;
    private static boolean flySpeedOverridden = false;

    private static boolean jetpackEngaged = false;
    private static int jumpHoldTicks = 0;
    private static double preTickVelocityY = 0.0;
    private static double pendingTravelY = Double.NaN;
    private static int flyingTicks = 0;
    private static int miningSyncGraceTicks = 0;
    private static boolean sentOnGroundToServer = false;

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

    public static boolean shouldFixAirMining(Player player) {
        if (!isAirMiningFixEnabled() || player == null) {
            return false;
        }
        if (player.isSpectator() || player.isPassenger()) {
            return false;
        }
        Abilities abilities = player.getAbilities();
        if (!abilities.mayfly || !abilities.flying) {
            return false;
        }
        if (player instanceof LocalPlayer) {
            // Wait until the server has processed flying=true and cleared fallDistance,
            // and never spoof onGround while still falling rapidly.
            return flyingTicks >= AIR_MINING_SAFE_FLYING_TICKS
                    && player.getDeltaMovement().y >= AIR_MINING_MAX_FALL_VELOCITY;
        }
        return true;
    }

    public static boolean shouldSyncOnGroundForMining(LocalPlayer player) {
        if (!shouldFixAirMining(player) || player.onGround()) {
            sentOnGroundToServer = false;
            return false;
        }
        boolean active = isActivelyMining() || miningSyncGraceTicks > 0;
        sentOnGroundToServer = active;
        return active;
    }

    public static void onBeforeAttackBlock(LocalPlayer player) {
        if (!shouldFixAirMining(player) || player.onGround()) {
            return;
        }
        miningSyncGraceTicks = 2;
        if (!sentOnGroundToServer && player.connection != null) {
            //? if >=1.21.3 {
            player.connection.send(new ServerboundMovePlayerPacket.StatusOnly(true, player.horizontalCollision));
            //?} else {
            /*player.connection.send(new ServerboundMovePlayerPacket.StatusOnly(true));
            *///?}
            sentOnGroundToServer = true;
        }
    }

    private static boolean isActivelyMining() {
        if (CLIENT == null || CLIENT.gameMode == null) {
            return false;
        }
        if (CLIENT.gameMode.isDestroying()) {
            return true;
        }
        return ModUtils.getScreen(CLIENT) == null
                && CLIENT.options != null
                && CLIENT.options.keyAttack.isDown()
                && CLIENT.hitResult != null
                && CLIENT.hitResult.getType() == HitResult.Type.BLOCK;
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
        return Mth.clamp(speed, MIN_SPEED, MAX_SPEED);
    }

    public static boolean canUseCustomJetpack(LocalPlayer player) {
        if (!isFeatureEnabled() || player == null) {
            return false;
        }
        if (player.isSpectator() || player.isPassenger()) {
            return false;
        }
        return player.getAbilities().mayfly;
    }

    public static boolean isCreateJetpackModeActive(LocalPlayer player) {
        if (!isCreateJetpackModeEnabled() || !canUseCustomJetpack(player)) {
            return false;
        }
        if (isGliding(player)) {
            return false;
        }
        //? if >=1.21.11 {
        if (CLIENT != null && CLIENT.gameMode != null && CLIENT.gameMode.isSpectator()) {
        //?} else {
        /*if (CLIENT != null && CLIENT.gameMode != null && CLIENT.gameMode.isAlwaysFlying()) {
        *///?}
            return false;
        }
        return true;
    }

    public static void onServerAbilitiesUpdate(ClientboundPlayerAbilitiesPacket packet) {
        if (packet == null) {
            return;
        }
        lastServerFlySpeed = packet.getFlyingSpeed();
        hasServerFlySpeed = true;

        LocalPlayer player = CLIENT != null ? CLIENT.player : null;
        if (!packet.canFly() || player == null || !canUseCustomJetpack(player)) {
            resetFlightState();
            flySpeedOverridden = false;
            return;
        }

        applyFlySpeed(player, VANILLA_FLY_SPEED * (float) getConfiguredSpeed());
    }

    public static void onConfigChanged(Minecraft client) {
        LocalPlayer player = client != null ? client.player : null;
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
            resetCreateJetpackState();
        }
    }

    public static void resetState() {
        hasServerFlySpeed = false;
        lastServerFlySpeed = VANILLA_FLY_SPEED;
        flySpeedOverridden = false;
        resetFlightState();
    }

    private static void resetCreateJetpackState() {
        jetpackEngaged = false;
        jumpHoldTicks = 0;
        preTickVelocityY = 0.0;
        pendingTravelY = Double.NaN;
    }

    private static void resetFlightState() {
        resetCreateJetpackState();
        flyingTicks = 0;
        miningSyncGraceTicks = 0;
        sentOnGroundToServer = false;
    }

    public static void onTickMovementHead(LocalPlayer player) {
        pendingTravelY = Double.NaN;

        if (miningSyncGraceTicks > 0) {
            miningSyncGraceTicks--;
        }

        if (player != null && player.getAbilities().mayfly && player.getAbilities().flying
                && !player.isSpectator() && !player.isPassenger()) {
            flyingTicks = Math.min(flyingTicks + 1, 1000);
        } else {
            flyingTicks = 0;
            miningSyncGraceTicks = 0;
            sentOnGroundToServer = false;
        }

        if (!canUseCustomJetpack(player)) {
            restoreServerFlySpeed(player);
            resetFlightState();
            return;
        }

        if (!hasServerFlySpeed) {
            lastServerFlySpeed = player.getAbilities().getFlyingSpeed();
            hasServerFlySpeed = true;
        }

        if (!isCreateJetpackModeActive(player)) {
            applyFlySpeed(player, VANILLA_FLY_SPEED * (float) getConfiguredSpeed());
            resetCreateJetpackState();
            return;
        }

        // Prevent vanilla double-tap Space from toggling creative flight while in Create jetpack mode
        ((IPlayerEntityJetpackAccess) player).skyblockm$resetAbilityResyncCountdown();
        preTickVelocityY = player.getDeltaMovement().y;
    }

    public static void onPreSuperTickMovement(LocalPlayer player) {
        if (!isCreateJetpackModeActive(player)) {
            return;
        }

        Abilities abilities = player.getAbilities();
        boolean jumping = isJumping(player);
        boolean sneaking = isSneaking(player);

        if (jumping) {
            jumpHoldTicks++;
        } else {
            jumpHoldTicks = 0;
        }

        boolean inDeepWater = player.isUnderWater() || (player.isSwimming() && player.isInWater());
        if (inDeepWater && !jetpackEngaged) {
            if (abilities.flying) {
                jetpackEngaged = true;
            } else {
                return;
            }
        }

        boolean onGround = player.onGround();
        boolean climbing = player.onClimbable();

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
                    player.onUpdateAbilities();
                }
            }
        }

        if (!jetpackEngaged || !abilities.flying) {
            applyFlySpeed(player, VANILLA_FLY_SPEED * (float) getConfiguredSpeed());
            return;
        }

        double speed = getConfiguredSpeed();
        double accelScale = Mth.clamp(speed, 0.4, 2.5);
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

        Vec3 vel = player.getDeltaMovement();
        player.setDeltaMovement(vel.x, newVy, vel.z);
        pendingTravelY = newVy;
    }

    public static void onAfterPlayerTravel(LocalPlayer player) {
        if (Double.isNaN(pendingTravelY)) {
            return;
        }
        double targetY = pendingTravelY;
        pendingTravelY = Double.NaN;

        if (!isCreateJetpackModeActive(player) || !player.getAbilities().flying) {
            return;
        }

        Vec3 vel = player.getDeltaMovement();
        double finalY = player.verticalCollision ? 0.0 : targetY;
        player.setDeltaMovement(vel.x, finalY, vel.z);
    }

    public static void onPostTickMovement(LocalPlayer player) {
        pendingTravelY = Double.NaN;
        if (player == null) {
            return;
        }
        if (!player.getAbilities().flying || (player.onGround() && !isJumping(player))) {
            jetpackEngaged = false;
        }
    }

    private static void applyFlySpeed(LocalPlayer player, float targetSpeed) {
        Abilities abilities = player.getAbilities();
        if (Math.abs(abilities.getFlyingSpeed() - targetSpeed) > 1.0e-5f) {
            abilities.setFlyingSpeed(targetSpeed);
        }
        flySpeedOverridden = true;
    }

    private static void restoreServerFlySpeed(LocalPlayer player) {
        if (!flySpeedOverridden || player == null) {
            return;
        }
        float restore = hasServerFlySpeed ? lastServerFlySpeed : VANILLA_FLY_SPEED;
        player.getAbilities().setFlyingSpeed(restore);
        flySpeedOverridden = false;
    }

    private static boolean isJumping(LocalPlayer player) {
        //? if >=1.21.3 {
        return player.input.keyPresses.jump();
        //?} else {
        /*return player.input.jumping;
        *///?}
    }

    private static boolean isSneaking(LocalPlayer player) {
        //? if >=1.21.3 {
        return player.input.keyPresses.shift();
        //?} else {
        /*return player.input.shiftKeyDown;
        *///?}
    }

    private static boolean isGliding(LocalPlayer player) {
        //? if >=1.21.3 {
        return player.isFallFlying();
        //?} else {
        /*return player.isFallFlying();
        *///?}
    }
}
