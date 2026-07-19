package tfh.betterpainting.mixin;

import tfh.betterpainting.Betterpainting;
import tfh.betterpainting.component.LockedPaintingComponent;
import tfh.betterpainting.entity.PaintingData;
import tfh.betterpainting.entity.PaintingData.IPaintingEntityData;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.decoration.painting.PaintingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PaintingEntity.class)
public abstract class PaintingEntityMixin implements IPaintingEntityData {

    @Unique
    private PaintingData betterpainting$data = new PaintingData();

    @Override
    public PaintingData getPaintingData() {
        return betterpainting$data;
    }

    @Override
    public void setPaintingData(PaintingData data) {
        if (data != null) {
            this.betterpainting$data = data;
        }
    }

    @Inject(method = "writeCustomDataToNbt", at = @At("HEAD"))
    private void onWriteCustomDataToNbt(NbtCompound nbt, CallbackInfo ci) {
        if (betterpainting$data != null) {
            betterpainting$data.writeNbt(nbt);
        }
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("HEAD"))
    private void onReadCustomDataFromNbt(NbtCompound nbt, CallbackInfo ci) {
        if (betterpainting$data == null) {
            betterpainting$data = new PaintingData();
        }
        betterpainting$data.readNbt(nbt);
    }

    // 注入 onBreak 方法，在画被破坏时生成锁定掉落物
    @Inject(method = "onBreak", at = @At("HEAD"), cancellable = true)
    private void onBreakInject(Entity entity, CallbackInfo ci) {
        PaintingEntity painting = (PaintingEntity) (Object) this;
        PaintingData data = PaintingData.fromEntity(painting);

        if (data != null && data.isLocked()) {
            // 取消原版掉落逻辑
            ci.cancel();

            // 手动生成掉落物
            World world = painting.getWorld();
            Identifier variantId = data.getLockedVariantId();

            if (variantId != null) {
                // 创建带锁定组件的画物品
                ItemStack stack = new ItemStack(Items.PAINTING);
                stack.set(Betterpainting.LOCKED_PAINTING_COMPONENT, new LockedPaintingComponent(variantId));

                // 生成掉落物实体
                ItemEntity itemEntity = new ItemEntity(
                        world,
                        painting.getX(),
                        painting.getY(),
                        painting.getZ(),
                        stack
                );
                itemEntity.setToDefaultPickupDelay();
                world.spawnEntity(itemEntity);
            }

            // 移除画实体
            painting.discard();
        }
    }
}