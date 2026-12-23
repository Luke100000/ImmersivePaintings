package net.conczin.immersive_paintings.entity;

import net.conczin.immersive_paintings.*;
import net.conczin.immersive_paintings.compat.PaintingImports;
import net.conczin.immersive_paintings.config.CommonConfig;
import net.conczin.immersive_paintings.network.NetworkHandler;
import net.conczin.immersive_paintings.network.payload.s2c.OpenGuiPayload;
import net.conczin.immersive_paintings.registration.Configs;
import net.conczin.immersive_paintings.registration.Entities;
import net.conczin.immersive_paintings.registration.Items;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Predicate;

public class ImmersivePaintingEntity extends HangingEntity {
    public static final int MAX_DEPTH_OFFSET = 16;

    private static final int HIT_WINDOW_TICKS = 10;

    protected static final Predicate<Entity> PREDICATE = entity -> entity instanceof ImmersivePaintingEntity;

    private static final EntityDataAccessor<ResourceLocation> MOTIVE = SynchedEntityData.defineId(ImmersivePaintingEntity.class, Entities.TRACKED_IDENTIFIER);
    private static final EntityDataAccessor<ResourceLocation> FRAME = SynchedEntityData.defineId(ImmersivePaintingEntity.class, Entities.TRACKED_IDENTIFIER);
    private static final EntityDataAccessor<ResourceLocation> MATERIAL = SynchedEntityData.defineId(ImmersivePaintingEntity.class, Entities.TRACKED_IDENTIFIER);

    private static final EntityDataAccessor<Integer> WIDTH = SynchedEntityData.defineId(ImmersivePaintingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HEIGHT = SynchedEntityData.defineId(ImmersivePaintingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DEPTH_OFFSET = SynchedEntityData.defineId(ImmersivePaintingEntity.class, EntityDataSerializers.INT);

    private int rotation;
    private long wobbleUntil;

    public ImmersivePaintingEntity(EntityType<? extends HangingEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void setDirection(Direction direction) {
        setDirection(direction, rotation);
    }

    public void setDirection(Direction direction, int rotation) {
        if (direction == null)
            return;

        this.direction = direction;
        this.rotation = rotation;

        if (direction.getAxis().isHorizontal()) {
            absRotateTo(direction.get2DDataValue() * 90, 0);
        } else {
            absRotateTo(rotation, direction == Direction.UP ? 90.0f : -90.0f);
        }

        recalculateBoundingBox();
    }

    public void setPos(BlockPos pos) {
        this.pos = pos;
    }

    @Override
    public void tick() {
        if (!level().isClientSide && !level().isLoaded(pos.relative(direction.getOpposite()))) {
            return;
        }
        super.tick();
    }

    @Override
    protected AABB calculateBoundingBox(BlockPos pos, Direction side) {
        Vec3 front = Vec3.atLowerCornerOf(side.getNormal());
        Vec3 up = side.getAxis().isVertical() ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0);
        Vec3 cross = up.cross(front);

        if (rotation != 0) {
            float radians = (float) (rotation * Math.PI / 180.0);
            up = up.yRot(radians);
            cross = cross.yRot(radians);
        }

        // TODO: Add option to disable this offset logic and have paintings center on the block instead of the corner
        double dx = offsetForPaintingSize(getPaintingWidth());
        double dy = offsetForPaintingSize(getPaintingHeight());

        Direction facing;
        Direction counter;
        if (side.getAxis().isVertical()) {
            facing = Direction.fromYRot(rotation);
            if (side.equals(Direction.UP)) {
                facing = facing.getOpposite();
                counter = facing.getClockWise();
            } else { // Direction.DOWN
                counter = facing.getCounterClockWise();
            }
        } else {
            facing = Direction.UP;
            counter = side.getCounterClockWise();
        }

        Vec3 vec3d = Vec3.atCenterOf(pos)
                .relative(side, -0.46875 + getDepthOffset() / 16.0)
                .relative(counter, dx)
                .relative(facing, dy);

        Vec3 shift = up.scale(getPaintingHeight())
                .add(cross.scale(getPaintingWidth()))
                .add(front.scale(0.0625)); // 1 / 16

        return AABB.ofSize(vec3d, shift.x(), shift.y(), shift.z());
    }

    private double offsetForPaintingSize(int size) {
        return size % 2 == 0 ? (double) 0.5F : (double) 0.0F;
    }

    @Override
    public boolean survives() {
        if (Configs.COMMON.testIfSpaceEmpty && !level().noCollision(this)) {
            return false;
        }

        BlockPos blockPos = pos.relative(direction.getOpposite());
        BlockState blockState = level().getBlockState(blockPos);
        if (Configs.COMMON.requireSolidSupport && !blockState.isSolid() && !DiodeBlock.isDiode(blockState)) {
            return false;
        }

        return level().getEntities(this, getBoundingBox(), PREDICATE).stream().noneMatch(v -> ((ImmersivePaintingEntity) v).direction == direction);
    }

    @Override
    public boolean canBeCollidedWith() {
        return Configs.COMMON.paintingsHaveCollision;
    }

    @Override
    public void move(MoverType type, Vec3 movement) {
        if (Configs.COMMON.canOnlyBeDestroyedByPlayer) return;

        super.move(type, movement);
    }

    @Override
    public void push(double x, double y, double z) {
        if (Configs.COMMON.canOnlyBeDestroyedByPlayer) return;

        super.push(x, y, z);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) return false;
        if (Configs.COMMON.canOnlyBeDestroyedByPlayer && !(source.getDirectEntity() instanceof Player)) return false;
        if (source.getEntity() instanceof Player player && !canBeModifiedBy(player)) return false;

        if (!level().isClientSide) {
            long gameTime = level().getGameTime();
            if (gameTime < wobbleUntil) {
                return super.hurt(source, amount);
            }

            wobbleUntil = gameTime + HIT_WINDOW_TICKS;
            level().broadcastEntityEvent(this, EntityEvent.ARMORSTAND_WOBBLE);
        }

        return true;
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == EntityEvent.ARMORSTAND_WOBBLE) {
            wobbleUntil = level().getGameTime() + HIT_WINDOW_TICKS;
        } else {
            super.handleEntityEvent(event);
        }
    }

    public float getWobble(float tickDelta) {
        float remaining = (float) (wobbleUntil - level().getGameTime()) - tickDelta;
        if (remaining <= 0) return 0;
        return Mth.sin(remaining * Mth.HALF_PI) * remaining * 0.2F;
    }

    public boolean canBeModifiedBy(Player player) {
        return !player.isSpectator() && (player.mayBuild() || !Configs.COMMON.protectFromAdventureMode) && level().mayInteract(player, pos);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!canBeModifiedBy(player)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer
                && !PaintingImports.interact(this, serverPlayer, InteractionHand.MAIN_HAND)
                && !PaintingImports.interact(this, serverPlayer, InteractionHand.OFF_HAND)) {
            CommonConfig config = Configs.COMMON;
            NetworkHandler.sendToClient(serverPlayer, new OpenGuiPayload(
                    OpenGuiPayload.GuiType.EDITOR, getId(),
                    config.minPaintingResolution, config.maxPaintingResolution,
                    config.showOtherPlayersPaintings,
                    Permission.UPLOAD.check(serverPlayer), Permission.MODERATE.check(serverPlayer)
            ));
        }
        // Also on the client, as it would use the held item otherwise
        return InteractionResult.CONSUME;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(getItem());
    }

    @Override
    public void dropItem(@Nullable Entity entity) {
        if (level().getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) {
            playSound(SoundEvents.PAINTING_BREAK, 1.0F, 1.0F);
            if (entity instanceof Player playerEntity && playerEntity.hasInfiniteMaterials()) {
                return;
            }

            spawnAtLocation(getItem());
        }
    }

    @Override
    public void moveTo(double x, double y, double z, float yRot, float xRot) {
        // Placement supplies the visible center; round back to the nearest attachment block.
        Vec3 offset = calculateBoundingBox(BlockPos.ZERO, direction).getCenter();
        setPos(x - offset.x + 0.5, y - offset.y + 0.5, z - offset.z + 0.5);
    }

    // Network updates use attachment coordinates so resizing cannot shift the painting.
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        this.setPos(x, y, z);
    }

    @Override
    public Vec3 trackingPosition() {
        return Vec3.atLowerCornerOf(this.pos);
    }


    @Override
    public void playPlacementSound() {
        playSound(SoundEvents.PAINTING_PLACE, 1.0f, 1.0f);
    }

    @Override
    public void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(MOTIVE, Main.locate("none"));
        builder.define(FRAME, Main.locate("none"));
        builder.define(MATERIAL, Main.locate("none"));
        builder.define(WIDTH, 1);
        builder.define(HEIGHT, 1);
        builder.define(DEPTH_OFFSET, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
        if (MOTIVE.equals(data)) {
            Optional<Painting> painting;
            if (level().isClientSide) {
                painting = ClientPaintingManager.getPainting(getMotive());
            } else {
                painting = ServerPaintingManager.getPainting(getServer(), getMotive());
            }

            painting.ifPresent((p) -> {
                getEntityData().set(WIDTH, Math.max(p.width(), 1));
                getEntityData().set(HEIGHT, Math.max(p.height(), 1));

                recalculateBoundingBox();
            });
        } else if (DEPTH_OFFSET.equals(data)) {
            recalculateBoundingBox();
        }

        super.onSyncedDataUpdated(data);
    }

    /*
     * Both direction and rotation need to be present in the spawn packet for the client
     * To avoid any issues with yaw/pitch being set externally, pack the values into entityData
     *
     *
     * NOTE: This will probably never need a change, but should direction become
     * larger than a byte there will need to be a way to future-proof this
     */
    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity entityTrackerEntry) {
        return new ClientboundAddEntityPacket(this, (rotation << 4) | (byte) direction.get3DDataValue(), getPos());
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        setPos(BlockPos.containing(packet.getX(), packet.getY(), packet.getZ()));
        int data = packet.getData();
        setDirection(Direction.from3DDataValue(data & 15), data >> 4);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag nbt) {
        SynchedEntityData tracker = getEntityData();
        nbt.putString("Motive", tracker.get(MOTIVE).toString());
        nbt.putString("Frame", tracker.get(FRAME).toString());
        nbt.putString("Material", tracker.get(MATERIAL).toString());
        nbt.putInt("Facing", direction.get3DDataValue());
        nbt.putInt("Rotation", rotation);
        nbt.putInt("DepthOffset", getDepthOffset());
        super.addAdditionalSaveData(nbt);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag nbt) {
        setFrame(ResourceLocation.parse(nbt.getString("Frame")));
        setMaterial(ResourceLocation.parse(nbt.getString("Material")));
        this.direction = Direction.from3DDataValue(nbt.getInt("Facing"));
        this.rotation = nbt.getInt("Rotation");

        // Wait until additional data has been loaded to set motive,
        // saving the number of times that the painting calculates its bounding box.
        super.readAdditionalSaveData(nbt);
        setMotive(ResourceLocation.parse(nbt.getString("Motive")));

        setDepthOffset(nbt.getInt("DepthOffset"));
    }

    public Item getItem() {
        return Items.PAINTING;
    }

    public boolean isGraffiti() {
        return false;
    }

    public boolean isGlowing() {
        return false;
    }

    public int getDepthOffset() {
        return getEntityData().get(DEPTH_OFFSET);
    }

    public void setDepthOffset(int offset) {
        getEntityData().set(DEPTH_OFFSET, Mth.clamp(offset, -MAX_DEPTH_OFFSET, MAX_DEPTH_OFFSET));
    }

    public int getPaintingWidth() {
        return getEntityData().get(WIDTH);
    }

    public int getPaintingHeight() {
        return getEntityData().get(HEIGHT);
    }

    public ResourceLocation getMotive() {
        return getEntityData().get(MOTIVE);
    }

    public void setMotive(ResourceLocation motive) {
        getEntityData().set(MOTIVE, motive);
    }

    public ResourceLocation getFrame() {
        return getEntityData().get(FRAME);
    }

    public void setFrame(ResourceLocation frame) {
        getEntityData().set(FRAME, frame);
    }

    public ResourceLocation getMaterial() {
        return getEntityData().get(MATERIAL);
    }

    public void setMaterial(ResourceLocation material) {
        getEntityData().set(MATERIAL, material);
    }
}
