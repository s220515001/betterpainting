package tfh.betterpainting.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Identifier;

public record LockedPaintingComponent(Identifier variantId) {
    public static final Codec<LockedPaintingComponent> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    Identifier.CODEC.fieldOf("variant").forGetter(LockedPaintingComponent::variantId)
            ).apply(instance, LockedPaintingComponent::new)
    );

    public LockedPaintingComponent {
        if (variantId == null) {
            throw new IllegalArgumentException("variantId cannot be null");
        }
    }
}