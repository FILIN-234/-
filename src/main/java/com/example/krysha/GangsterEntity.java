package com.example.krysha;

import java.util.EnumSet;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

public class GangsterEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> SKIN =
            SynchedEntityData.defineId(GangsterEntity.class, EntityDataSerializers.INT);

    private boolean leader;
    @Nullable
    private UUID gangId;

    public GangsterEntity(EntityType<? extends GangsterEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.ATTACK_DAMAGE, 2.0D)
                .add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    public boolean isHostileGang() {
        return getType() == KryshaMod.HOSTILE.get();
    }

    public int getSkin() {
        return entityData.get(SKIN);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SKIN, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.1D, true));
        goalSelector.addGoal(2, new FollowLeaderGoal());
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                player -> isHostileGang() && level().getDayTime() / 24000L >= KryshaMod.GRACE_DAYS.get()));
    }

    /** Делает этого гопника участником банды: оружие, здоровье, метка над головой. */
    public void joinGang(UUID id, boolean asLeader) {
        gangId = id;
        leader = asLeader;
        entityData.set(SKIN, random.nextInt(3));

        ItemStack weapon = new ItemStack(asLeader ? KryshaMod.PIPE.get()
                : random.nextBoolean() ? KryshaMod.BAT.get() : KryshaMod.KNIFE.get());
        setItemSlot(EquipmentSlot.MAINHAND, weapon);

        if (asLeader) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(32.0D);
            setHealth(32.0F);
        }

        ChatFormatting color = isHostileGang() ? ChatFormatting.RED : ChatFormatting.GREEN;
        String mood = isHostileGang() ? "label.krysha.hostile" : "label.krysha.neutral";
        Component label = Component.translatable(mood).withStyle(color);
        if (asLeader) {
            label = Component.translatable("label.krysha.leader").withStyle(ChatFormatting.GOLD)
                    .append(" ").append(label);
        }
        setCustomName(label);
        setCustomNameVisible(true);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
            MobSpawnType reason, @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        // Яйцо призыва создаёт сразу всю банду: лидера и 2–4 бойцов
        if (reason == MobSpawnType.SPAWN_EGG) {
            joinGang(getUUID(), true);
            GangSpawner.spawnFollowers(level.getLevel(), this);
        }
        return result;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (attacker instanceof GangsterEntity other && sameGang(other)) {
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && attacker instanceof LivingEntity living) {
            if (living instanceof Player player && player.isCreative()) {
                return true;
            }
            for (GangsterEntity mate : level().getEntitiesOfClass(GangsterEntity.class,
                    getBoundingBox().inflate(24.0D))) {
                if (mate != this && sameGang(mate) && mate.getTarget() == null) {
                    mate.setTarget(living);
                }
            }
        }
        return hurt;
    }

    private boolean sameGang(GangsterEntity other) {
        return gangId != null && gangId.equals(other.gangId);
    }

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Leader", leader);
        tag.putInt("Skin", getSkin());
        if (gangId != null) {
            tag.putUUID("Gang", gangId);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        leader = tag.getBoolean("Leader");
        entityData.set(SKIN, tag.getInt("Skin"));
        if (tag.hasUUID("Gang")) {
            gangId = tag.getUUID("Gang");
        }
    }

    /** Бойцы держатся рядом с лидером. ID банды равен UUID лидера. */
    private class FollowLeaderGoal extends Goal {
        private Entity boss;

        FollowLeaderGoal() {
            setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (leader || gangId == null || getTarget() != null
                    || !(level() instanceof ServerLevel server)) {
                return false;
            }
            boss = server.getEntity(gangId);
            return boss != null && boss.isAlive() && distanceToSqr(boss) > 36.0D;
        }

        @Override
        public boolean canContinueToUse() {
            return getTarget() == null && boss.isAlive() && distanceToSqr(boss) > 9.0D;
        }

        @Override
        public void tick() {
            if (tickCount % 10 == 0) {
                getNavigation().moveTo(boss, 0.9D);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }
}
