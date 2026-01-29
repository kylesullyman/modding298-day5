package com.example.examplemod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class CorgiEntity extends Wolf {
    // Track baby age (in ticks) - negative = baby, 0+ = adult
    private static final EntityDataAccessor<Integer> DATA_CORGI_AGE =
            SynchedEntityData.defineId(CorgiEntity.class, EntityDataSerializers.INT);

    // Track color variant (0 = standard, 1 = blue, 2 = red)
    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(CorgiEntity.class, EntityDataSerializers.INT);

    // Timer for lazy sitting behavior
    private int lazySitTimer = 0;

    public CorgiEntity(EntityType<? extends Wolf> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CORGI_AGE, 0);
        builder.define(DATA_VARIANT, 0);
    }

    // ========== AGE METHODS ==========

    public int getCorgiAge() {
        return this.entityData.get(DATA_CORGI_AGE);
    }

    public void setCorgiAge(int age) {
        this.entityData.set(DATA_CORGI_AGE, age);
        this.refreshDimensions();
    }

    @Override
    public boolean isBaby() {
        return this.getCorgiAge() < 0;
    }

    public void setBaby(boolean baby) {
        this.setCorgiAge(baby ? -24000 : 0); // -24000 ticks = 20 minutes to grow up
    }

    // ========== VARIANT METHODS ==========

    public int getVariant() {
        return this.entityData.get(DATA_VARIANT);
    }

    public void setVariant(int variant) {
        this.entityData.set(DATA_VARIANT, variant);
    }

    public void setRandomVariant(RandomSource random) {
        // 0 = standard, 1 = blue, 2 = red
        this.setVariant(random.nextInt(3));
    }

    // ========== CUSTOM BEHAVIORS ==========

    @Override
    public void aiStep() {
        super.aiStep();

        // Age up baby corgis over time (server side only)
        if (!this.level().isClientSide && this.isBaby()) {
            int age = this.getCorgiAge();
            age++;
            this.setCorgiAge(age);

            // When they reach adulthood, show growth particles
            if (age == 0) {
                this.level().broadcastEntityEvent(this, (byte) 7);
            }
        }

        // Lazy sit behavior (adult corgis only, when tamed)
        if (!this.level().isClientSide && !this.isBaby() && this.isTame()) {
            lazySitTimer++;

            // Every 10 seconds (200 ticks), 20% chance to randomly sit
            if (lazySitTimer >= 200) {
                lazySitTimer = 0;
                if (this.random.nextFloat() < 0.2f && !this.isOrderedToSit()) {
                    this.setOrderedToSit(true);
                }
            }

            // If lazily sitting, unsit after a random time (5-10 seconds)
            if (this.isOrderedToSit() && this.random.nextFloat() < 0.005f) {
                this.setOrderedToSit(false);
            }
        }
    }

    @Override
    public boolean isFood(ItemStack stack) {
        // Corgis are picky eaters - only beef!
        return stack.is(Items.BEEF) || stack.is(Items.COOKED_BEEF);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack itemstack = player.getItemInHand(hand);

        // Handle petting (empty hand while tamed and not a baby)
        if (this.isTame() && !this.isBaby() && itemstack.isEmpty() && !this.level().isClientSide) {
            // 10% chance to drop poop when petted
            if (this.random.nextFloat() < 0.1f) {
                ServerLevel serverLevel = (ServerLevel) this.level();
                this.spawnAtLocation(serverLevel, ExampleMod.POOP.get());
            }
        }

        return super.mobInteract(player, hand);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (DATA_CORGI_AGE.equals(key)) {
            this.refreshDimensions();
        }
        super.onSyncedDataUpdated(key);
    }

    @Override
    @Nullable
    public Wolf getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        CorgiEntity baby = ModEntities.CORGI.get().create(level, net.minecraft.world.entity.EntitySpawnReason.BREEDING);
        if (baby != null) {
            baby.setBaby(true);

            // Inherit variant from one parent randomly
            if (otherParent instanceof CorgiEntity otherCorgi) {
                baby.setVariant(level.random.nextBoolean() ?
                        this.getVariant() : otherCorgi.getVariant());
            } else {
                baby.setVariant(this.getVariant());
            }

            // Inherit tamed status from parent
            if (this.isTame()) {
                Player owner = (Player) this.getOwner();
                if (owner != null) {
                    baby.tame(owner);
                }
            }
        }
        return baby;
    }
}
