package tfh.betterpainting.callback;

import net.minecraft.item.Item;
import net.minecraft.item.tooltip.TooltipType;
import tfh.betterpainting.Betterpainting;
import tfh.betterpainting.component.LockedPaintingComponent;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.decoration.painting.PaintingVariant;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;

public class PaintingTooltipHandler {
    public static void register() {
        ItemTooltipCallback.EVENT.register((ItemStack stack, Item.TooltipContext context, TooltipType type, List<Text> lines) -> {
            if (stack.getItem() == Items.PAINTING && stack.contains(Betterpainting.LOCKED_PAINTING_COMPONENT)) {
                LockedPaintingComponent comp = stack.get(Betterpainting.LOCKED_PAINTING_COMPONENT);
                if (comp != null) {
                    Identifier variantId = comp.variantId();
                    MinecraftClient client = MinecraftClient.getInstance();
                    if (client.world != null) {
                        var variant = client.world.getRegistryManager()
                                .get(RegistryKeys.PAINTING_VARIANT)
                                .get(variantId);
                        if (variant != null) {
                            // 使用翻译键，并传入画作名称
                            String name = variantId.getPath();
                            lines.add(Text.translatable("item.betterpainting.locked_with_name", name));
                        } else {
                            lines.add(Text.translatable("item.betterpainting.locked"));
                        }
                    } else {
                        lines.add(Text.translatable("item.betterpainting.locked"));
                    }
                }
            }
        });
    }
}