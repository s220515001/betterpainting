package tfh.betterpainting.mixin;

import tfh.betterpainting.entity.PaintingData;
import tfh.betterpainting.entity.PaintingData.IPaintingEntityData;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PaintingEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.decoration.painting.PaintingEntity;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PaintingEntityRenderer.class)
public abstract class PaintingEntityRendererMixin {

    @Inject(method = "render", at = @At("HEAD"))
    private void onRenderPainting(PaintingEntity painting, float yaw, float tickDelta, MatrixStack matrices,
                                  VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        PaintingData data = ((IPaintingEntityData) painting).getPaintingData();
        if (data == null) return;
        float rotation = data.getRotation();
        boolean mirrorX = data.isMirrorX();
        boolean mirrorY = data.isMirrorY();
        if (rotation != 0 || mirrorX || mirrorY) {
            matrices.push();
            matrices.translate(0.5f, 0.5f, 0.5f);
            if (rotation != 0) {
                matrices.multiply(new Quaternionf().rotateZ((float) Math.toRadians(rotation)));
            }
            float sx = mirrorX ? -1.0f : 1.0f;
            float sy = mirrorY ? -1.0f : 1.0f;
            if (mirrorX || mirrorY) {
                matrices.scale(sx, sy, 1.0f);
            }
            matrices.translate(-0.5f, -0.5f, -0.5f);
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void onRenderPaintingEnd(PaintingEntity painting, float yaw, float tickDelta, MatrixStack matrices,
                                     VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        PaintingData data = ((IPaintingEntityData) painting).getPaintingData();
        if (data == null) return;
        float rotation = data.getRotation();
        boolean mirrorX = data.isMirrorX();
        boolean mirrorY = data.isMirrorY();
        if (rotation != 0 || mirrorX || mirrorY) {
            matrices.pop();
        }
    }
}