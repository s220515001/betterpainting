package tfh.betterpainting.entity;

import net.minecraft.entity.decoration.painting.PaintingEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

public class PaintingData {
    private boolean locked = false;
    @Nullable
    private Identifier lockedVariantId = null;
    private int rotation = 0;
    private boolean mirrorX = false;
    private boolean mirrorY = false;

    public static final String KEY_LOCKED = "BetterPaintingLocked";
    public static final String KEY_LOCKED_VARIANT = "BetterPaintingLockedVariant";
    public static final String KEY_ROTATION = "BetterPaintingRotation";
    public static final String KEY_MIRROR_X = "BetterPaintingMirrorX";
    public static final String KEY_MIRROR_Y = "BetterPaintingMirrorY";

    public void writeNbt(NbtCompound nbt) {
        nbt.putBoolean(KEY_LOCKED, this.locked);
        if (this.lockedVariantId != null) {
            nbt.putString(KEY_LOCKED_VARIANT, this.lockedVariantId.toString());
        }
        nbt.putInt(KEY_ROTATION, this.rotation);
        nbt.putBoolean(KEY_MIRROR_X, this.mirrorX);
        nbt.putBoolean(KEY_MIRROR_Y, this.mirrorY);
    }

    public void readNbt(NbtCompound nbt) {
        this.locked = nbt.getBoolean(KEY_LOCKED);
        if (nbt.contains(KEY_LOCKED_VARIANT)) {
            this.lockedVariantId = Identifier.of(nbt.getString(KEY_LOCKED_VARIANT));
        } else {
            this.lockedVariantId = null;
        }
        this.rotation = nbt.getInt(KEY_ROTATION);
        this.mirrorX = nbt.getBoolean(KEY_MIRROR_X);
        this.mirrorY = nbt.getBoolean(KEY_MIRROR_Y);
    }

    public boolean isLocked() { return locked; }
    public void setLocked(boolean locked) { this.locked = locked; }
    @Nullable public Identifier getLockedVariantId() { return lockedVariantId; }
    public void setLockedVariantId(@Nullable Identifier lockedVariantId) { this.lockedVariantId = lockedVariantId; }
    public int getRotation() { return rotation; }
    public void setRotation(int rotation) { this.rotation = rotation % 360; if (this.rotation < 0) this.rotation += 360; }
    public void rotateClockwise() { this.rotation = (this.rotation + 90) % 360; }
    public boolean isMirrorX() { return mirrorX; }
    public void setMirrorX(boolean mirrorX) { this.mirrorX = mirrorX; }
    public void toggleMirrorX() { this.mirrorX = !this.mirrorX; }
    public boolean isMirrorY() { return mirrorY; }
    public void setMirrorY(boolean mirrorY) { this.mirrorY = mirrorY; }
    public void toggleMirrorY() { this.mirrorY = !this.mirrorY; }

    public static PaintingData fromEntity(PaintingEntity entity) {
        if (entity instanceof IPaintingEntityData) {
            return ((IPaintingEntityData) entity).getPaintingData();
        }
        // 如果 Mixin 未生效，返回一个默认数据
        return new PaintingData();
    }

    public static void saveToEntity(PaintingEntity entity, PaintingData data) {
        if (entity instanceof IPaintingEntityData) {
            ((IPaintingEntityData) entity).setPaintingData(data);
        }
    }

    public interface IPaintingEntityData {
        PaintingData getPaintingData();
        void setPaintingData(PaintingData data);
    }
}