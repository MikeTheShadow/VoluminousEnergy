package com.veteam.voluminousenergy.fluids;

import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.util.VEAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

import java.util.function.Supplier;


/**
 * A fluid whose entity and item movement comes from its {@link VEFluidPhysics} preset and its density,
 * replacing the movement NeoForge applies to modded fluids by default.
 */
public class VEFlowingFluid extends BaseFlowingFluid {
    private static final double BODY_DENSITY = 1010.0D;
    private static final double FLUID_GRAVITY_SCALE = 0.375D;
    private static final double MAX_BUOYANT_ACCELERATION = 0.1D;
    private static final double WATER_ACCELERATION = 0.02D;
    private static final float SPRINTING_RETENTION = 0.9F;
    private static final float DEPTH_STRIDER_RETENTION = 0.54600006F;
    private static final float DOLPHINS_GRACE_RETENTION = 0.96F;
    private static final double CLIMBING_SPEED = 0.2D;
    private static final double STEP_UP_HEIGHT = 0.6D;
    private static final double STEP_UP_SPEED = 0.3D;
    private static final float AIR_DRAG = 0.91F;
    private static final float GROUND_SPEED_FACTOR = 0.21600002F;
    private static final float AIR_SPEED = 0.02F;
    private static final float SPRINTING_AIR_SPEED = 0.025999999F;
    private static final float PASSENGER_AIR_SPEED_FACTOR = 0.1F;
    private static final double CLIMBABLE_MAX_SPEED = 0.15D;
    private static final double AIR_VERTICAL_DRAG = 0.98D;
    // NeoForge's jumpInFluid impulse for non-water fluids, and vanilla's per-tick zeroing of tiny motion
    private static final double FLUID_JUMP_IMPULSE = 0.04D;
    private static final double JUMP_IMPULSE_TOLERANCE = 1.0E-4D;
    private static final double MOTION_ZEROING_THRESHOLD = 0.003D;
    private static final double GAS_LIFT = 0.01D;
    private static final double GAS_MAX_RISE_SPEED = 0.06D;
    private static final double GAS_FLOW_PUSH = 0.003D;
    private static final double LEVITATION_SPEED = 0.05D;
    private static final double LEVITATION_APPROACH = 0.2D;

    private static final float EXPLOSION_RESISTANCE = 1.0F;
    private static final float DRAG = 0.91F;

    private final VEFluidTraits traits;

    public VEFlowingFluid(Fluid.Properties properties, Supplier<? extends LiquidBlock> block, VEFluidTraits traits) {
        super(properties, block);
        this.traits = traits;
    }

    /**
     * The properties every fluid starts from: its bucket, and the defaults that differ from
     * {@link Fluid.Properties}' own. Without them mobs could not path through the fluid, and flying mobs
     * would keep their speed in it.
     *
     * @param name the fluid's registry path, which its bucket is named after
     */
    public static Fluid.Properties properties(String name) {
        return Fluid.Properties.of()
                .bucketItem(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, name + "_bucket")))
                .explosionResistance(EXPLOSION_RESISTANCE)
                .drag(DRAG)
                .pathfindable();
    }

    public VEFluidTraits getTraits() {
        return traits;
    }

    @Override
    public boolean move(LivingEntity entity, Vec3 movementVector, double gravity) {
        if (traits.physics().isGas()) {
            moveInGas(entity.level().getFluidState(entity.blockPosition()), entity, movementVector, gravity);
        } else {
            moveInLiquid(entity, movementVector, gravity);
        }
        return true;
    }

    @Override
    public void setItemMovement(ItemEntity entity) {
        Vec3 motion = entity.getDeltaMovement();
        if (traits.physics().isGas()) {
            entity.setDeltaMovement(motion.add(0.0D, -entity.getGravity(), 0.0D));
            return;
        }
        double horizontal = traits.physics().horizontalRetention();
        double vertical = motion.y * traits.physics().verticalRetention() + buoyantAcceleration(entity, entity.getGravity());
        entity.setDeltaMovement(motion.x * horizontal, vertical, motion.z * horizontal);
    }

    @Override
    public boolean canDrownIn(LivingEntity entity) {
        return super.canDrownIn(entity) && !entity.canBreatheUnderwater();
    }

    private void moveInLiquid(LivingEntity entity, Vec3 movementVector, double gravity) {
        double startY = entity.getY();
        float horizontalRetention = traits.physics().horizontalRetention();
        float acceleration = (float) WATER_ACCELERATION * traits.physics().acceleration();
        if (traits.physics().usesSwimAids()) {
            if (entity.isSprinting()) {
                horizontalRetention = SPRINTING_RETENTION;
            }
            float efficiency = (float) entity.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY);
            if (!entity.onGround()) {
                efficiency *= 0.5F;
            }
            if (efficiency > 0.0F) {
                horizontalRetention += (DEPTH_STRIDER_RETENTION - horizontalRetention) * efficiency;
                acceleration += (entity.getSpeed() - acceleration) * efficiency;
            }
            if (entity.hasEffect(MobEffects.DOLPHINS_GRACE)) {
                horizontalRetention = DOLPHINS_GRACE_RETENTION;
            }
        }
        acceleration *= (float) entity.getAttributeValue(NeoForgeMod.SWIM_SPEED);

        entity.moveRelative(acceleration, movementVector);
        entity.move(MoverType.SELF, entity.getDeltaMovement());
        Vec3 motion = entity.getDeltaMovement();
        if (entity.horizontalCollision && entity.onClimbable()) {
            motion = new Vec3(motion.x, CLIMBING_SPEED, motion.z);
        }
        double vertical = motion.y * traits.physics().verticalRetention() + buoyantAcceleration(entity, gravity);
        motion = new Vec3(motion.x * horizontalRetention, vertical, motion.z * horizontalRetention);
        entity.setDeltaMovement(motion);
        if (entity.horizontalCollision && entity.isFree(motion.x, motion.y + STEP_UP_HEIGHT - entity.getY() + startY, motion.z)) {
            entity.setDeltaMovement(motion.x, STEP_UP_SPEED, motion.z);
        }
    }

    /**
     * Mirrors vanilla air travel, because any non-air fluid makes vanilla treat the entity as swimming.
     * NeoForge's fluid jump impulse is undone here: on the ground it becomes a real jump, in mid-air it
     * is removed, detected against the vertical speed this method left on the previous tick.
     */
    private void moveInGas(FluidState state, LivingEntity entity, Vec3 movementVector, double gravity) {
        Level level = entity.level();
        removeFluidJumpImpulse(entity, gravity);

        BlockPos belowPos = entity.getBlockPosBelowThatAffectsMyMovement();
        float friction = level.getBlockState(belowPos).getFriction(level, belowPos, entity);
        float drag = (entity.onGround() ? friction * AIR_DRAG : AIR_DRAG) * traits.physics().horizontalRetention();
        Vec3 motion = relativeAirMovement(entity, movementVector, friction);

        double vertical = motion.y;
        MobEffectInstance levitation = entity.getEffect(MobEffects.LEVITATION);
        if (levitation != null) {
            vertical += (LEVITATION_SPEED * (levitation.getAmplifier() + 1) - vertical) * LEVITATION_APPROACH;
        } else if (isRisingGas(state, level, entity.blockPosition()) && !entity.isShiftKeyDown() && vertical < GAS_MAX_RISE_SPEED) {
            vertical = Math.min(vertical + GAS_LIFT, GAS_MAX_RISE_SPEED);
        } else {
            vertical -= gravity;
        }
        vertical *= AIR_VERTICAL_DRAG;

        Vec3 flowPush = state.getFlow(level, entity.blockPosition()).multiply(GAS_FLOW_PUSH, 0.0D, GAS_FLOW_PUSH);
        entity.setDeltaMovement(motion.x * drag + flowPush.x, vertical, motion.z * drag + flowPush.z);
        entity.setData(VEAttachments.GAS_VERTICAL_SPEED, vertical);
    }

    /**
     * Vanilla's air travel step before gravity and drag, rebuilt from public API because
     * {@link LivingEntity} keeps it private. Vanilla also lets holding jump climb a ladder; here only
     * walking into it does, because the jump flag is not visible.
     */
    private static Vec3 relativeAirMovement(LivingEntity entity, Vec3 input, float friction) {
        entity.moveRelative(airControlSpeed(entity, friction), input);
        entity.setDeltaMovement(limitOnClimbable(entity, entity.getDeltaMovement()));
        entity.move(MoverType.SELF, entity.getDeltaMovement());
        Vec3 motion = entity.getDeltaMovement();
        boolean canClimb = entity.onClimbable() || entity.wasInPowderSnow && PowderSnowBlock.canEntityWalkOnPowderSnow(entity);
        if (entity.horizontalCollision && canClimb) {
            motion = new Vec3(motion.x, CLIMBING_SPEED, motion.z);
        }
        return motion;
    }

    private static float airControlSpeed(LivingEntity entity, float friction) {
        if (entity.onGround()) {
            return entity.getSpeed() * (GROUND_SPEED_FACTOR / (friction * friction * friction));
        }
        if (entity instanceof Player player) {
            if (player.getAbilities().flying && !player.isPassenger()) {
                float flyingSpeed = player.getAbilities().getFlyingSpeed();
                return player.isSprinting() ? flyingSpeed * 2.0F : flyingSpeed;
            }
            return player.isSprinting() ? SPRINTING_AIR_SPEED : AIR_SPEED;
        }
        return entity.getControllingPassenger() instanceof Player ? entity.getSpeed() * PASSENGER_AIR_SPEED_FACTOR : AIR_SPEED;
    }

    private static Vec3 limitOnClimbable(LivingEntity entity, Vec3 motion) {
        if (!entity.onClimbable()) {
            return motion;
        }
        entity.resetFallDistance();
        double vertical = Math.max(motion.y, -CLIMBABLE_MAX_SPEED);
        if (vertical < 0.0D && !entity.getInBlockState().isScaffolding(entity) && entity.isSuppressingSlidingDownLadder() && entity instanceof Player) {
            vertical = 0.0D;
        }
        return new Vec3(Math.clamp(motion.x, -CLIMBABLE_MAX_SPEED, CLIMBABLE_MAX_SPEED), vertical, Math.clamp(motion.z, -CLIMBABLE_MAX_SPEED, CLIMBABLE_MAX_SPEED));
    }

    private static void removeFluidJumpImpulse(LivingEntity entity, double gravity) {
        Vec3 motion = entity.getDeltaMovement();
        double previous = entity.onGround() ? -gravity * AIR_VERTICAL_DRAG : entity.getData(VEAttachments.GAS_VERTICAL_SPEED);
        if (Math.abs(previous) < MOTION_ZEROING_THRESHOLD) {
            previous = 0.0D;
        }
        if (Double.isNaN(previous) || Math.abs(motion.y - previous - FLUID_JUMP_IMPULSE) > JUMP_IMPULSE_TOLERANCE) {
            return;
        }
        entity.setDeltaMovement(motion.x, previous, motion.z);
        if (entity.onGround()) {
            entity.jumpFromGround();
        }
    }

    /**
     * Whether the gas at {@code pos} is part of a rising column: flowing gas fed from the same gas below,
     * or any gas, including the source at the column's base, feeding flowing gas above it.
     */
    private static boolean isRisingGas(FluidState state, Level level, BlockPos pos) {
        FluidState above = level.getFluidState(pos.above());
        boolean feedsColumnAbove = !above.isSource() && above.is(state.getType());
        boolean fedFromBelow = !state.isSource() && level.getFluidState(pos.below()).is(state.getType());
        return feedsColumnAbove || fedFromBelow;
    }

    private double buoyantAcceleration(Entity entity, double gravity) {
        double submerged = Math.min(entity.getFluidHeight(this) / Math.max(entity.getBbHeight(), 1.0E-3F), 1.0D);
        double acceleration = gravity * FLUID_GRAVITY_SCALE * traits.physics().buoyancyScale() * (traits.density() * submerged / BODY_DENSITY - 1.0D);
        return Math.clamp(acceleration, -MAX_BUOYANT_ACCELERATION, MAX_BUOYANT_ACCELERATION);
    }
}
