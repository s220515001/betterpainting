package tfh.betterpainting.callback;

import net.minecraft.registry.entry.RegistryEntry;
import tfh.betterpainting.Betterpainting;
import tfh.betterpainting.BetterpaintingClient;
import tfh.betterpainting.component.LockedPaintingComponent;
import tfh.betterpainting.entity.PaintingData;
import tfh.betterpainting.entity.PaintingData.IPaintingEntityData;
import tfh.betterpainting.network.LockPaintingPayload;
import tfh.betterpainting.network.OpenGuiPayload;
import tfh.betterpainting.network.SelectPaintingPayload;
import tfh.betterpainting.network.TransformPaintingPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.painting.PaintingEntity;
import net.minecraft.entity.decoration.painting.PaintingVariant;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class PaintingInteractionHandler {

    private static final Set<UUID> BLOCK_NEXT_PAINTING_PLACE = new HashSet<>();

    public static void markPlayerBlockNext(PlayerEntity player) {
        BLOCK_NEXT_PAINTING_PLACE.add(player.getUuid());
    }

    private static boolean consumeBlockMark(PlayerEntity player) {
        return BLOCK_NEXT_PAINTING_PLACE.remove(player.getUuid());
    }

    public static ActionResult onUseBlock(PlayerEntity player, World world, Hand hand, BlockHitResult hitResult) {
        if (world.isClient()) {
            return handleClientUseBlock(player, hand);
        }

        if (consumeBlockMark(player)) {
            return ActionResult.SUCCESS;
        }

        ItemStack stack = player.getStackInHand(hand);
        if (stack.getItem() == Items.PAINTING && stack.contains(Betterpainting.LOCKED_PAINTING_COMPONENT)) {
            LockedPaintingComponent comp = stack.get(Betterpainting.LOCKED_PAINTING_COMPONENT);
            if (comp != null) {
                Identifier variantId = comp.variantId();
                placeLockedPainting(player, world, hand, hitResult, variantId);
                if (!player.isCreative()) {
                    stack.decrement(1);
                }
                return ActionResult.SUCCESS;
            }
        }

        return ActionResult.PASS;
    }

    @Environment(EnvType.CLIENT)
    private static ActionResult handleClientUseBlock(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (stack.getItem() != Items.PAINTING) {
            return ActionResult.PASS;
        }
        if (Screen.hasControlDown()) {
            ClientPlayNetworking.send(new OpenGuiPayload());
            BetterpaintingClient.openPaintingSelectionScreen();
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }

    private static void placeLockedPainting(PlayerEntity player, World world, Hand hand, BlockHitResult hitResult, Identifier variantId) {
        BlockPos clickedPos = hitResult.getBlockPos();
        Direction facing = hitResult.getSide();
        BlockPos placePos = clickedPos.offset(facing);

        RegistryEntry<PaintingVariant> variant = world.getRegistryManager()
                .get(RegistryKeys.PAINTING_VARIANT)
                .getEntry(RegistryKey.of(RegistryKeys.PAINTING_VARIANT, variantId))
                .orElse(null);

        if (variant == null) {
            return;
        }

        PaintingEntity painting = new PaintingEntity(world, placePos, facing, variant);
        world.spawnEntity(painting);

        // 恢复锁定状态
        PaintingData data = PaintingData.fromEntity(painting);
        if (data != null) {
            data.setLocked(true);
            data.setLockedVariantId(variantId);
            PaintingData.saveToEntity(painting, data);
        }
    }

    public static ActionResult onUseEntity(PlayerEntity player, World world, Hand hand, Entity entity, EntityHitResult hitResult) {
        if (world.isClient()) {
            return ActionResult.PASS;
        }
        if (!(entity instanceof PaintingEntity painting)) {
            return ActionResult.PASS;
        }
        ItemStack stack = player.getStackInHand(hand);
        if (stack.getItem() == Items.GLASS_PANE) {
            return handleLockPainting(player, painting, stack);
        }
        if (stack.getItem() == Items.WOODEN_AXE || stack.getItem() == Items.STONE_AXE ||
                stack.getItem() == Items.IRON_AXE || stack.getItem() == Items.GOLDEN_AXE ||
                stack.getItem() == Items.DIAMOND_AXE || stack.getItem() == Items.NETHERITE_AXE) {
            return handleUnlockPainting(player, painting);
        }
        return ActionResult.PASS;
    }

    private static ActionResult handleLockPainting(PlayerEntity player, PaintingEntity painting, ItemStack stack) {
        PaintingData data = PaintingData.fromEntity(painting);
        if (data == null) {
            player.sendMessage(Text.translatable("message.betterpainting.data_fail"), true);
            return ActionResult.FAIL;
        }
        if (data.isLocked()) {
            player.sendMessage(Text.translatable("message.betterpainting.already_locked"), true);
            return ActionResult.FAIL;
        }
        RegistryEntry<PaintingVariant> variant = painting.getVariant();
        if (variant == null || variant.getKey().isEmpty()) {
            return ActionResult.FAIL;
        }
        Identifier variantId = variant.getKey().get().getValue();
        data.setLocked(true);
        data.setLockedVariantId(variantId);
        PaintingData.saveToEntity(painting, data);
        if (!player.isCreative()) {
            stack.decrement(1);
        }
        player.sendMessage(Text.translatable("message.betterpainting.locked"), true);
        return ActionResult.SUCCESS;
    }

    private static ActionResult handleUnlockPainting(PlayerEntity player, PaintingEntity painting) {
        PaintingData data = PaintingData.fromEntity(painting);
        if (data == null) {
            player.sendMessage(Text.translatable("message.betterpainting.data_fail"), true);
            return ActionResult.FAIL;
        }
        if (!data.isLocked()) {
            player.sendMessage(Text.translatable("message.betterpainting.not_locked"), true);
            return ActionResult.FAIL;
        }
        data.setLocked(false);
        data.setLockedVariantId(null);
        PaintingData.saveToEntity(painting, data);
        player.sendMessage(Text.translatable("message.betterpainting.unlocked"), true);
        return ActionResult.SUCCESS;
    }

    public static void handleSelectPainting(SelectPaintingPayload payload, ServerPlayNetworking.Context context) {
        PlayerEntity player = context.player();
        World world = player.getWorld();
        BlockPos clickedPos = payload.pos();
        Direction facing = payload.facing();
        Identifier variantId = payload.variantId();

        if (player.squaredDistanceTo(clickedPos.getX() + 0.5, clickedPos.getY() + 0.5, clickedPos.getZ() + 0.5) > 64.0) {
            return;
        }

        RegistryEntry<PaintingVariant> variant = world.getRegistryManager()
                .get(RegistryKeys.PAINTING_VARIANT)
                .getEntry(RegistryKey.of(RegistryKeys.PAINTING_VARIANT, variantId))
                .orElse(null);

        if (variant == null) {
            player.sendMessage(Text.translatable("message.betterpainting.invalid_variant"), true);
            return;
        }

        BlockPos placePos = clickedPos.offset(facing);
        PaintingEntity painting = new PaintingEntity(world, placePos, facing, variant);
        world.spawnEntity(painting);

        PaintingData data = PaintingData.fromEntity(painting);
        if (data != null) {
            data.setRotation(payload.rotation());
            data.setMirrorX(payload.mirrorX());
            data.setMirrorY(payload.mirrorY());
            PaintingData.saveToEntity(painting, data);
        }

        if (!player.isCreative()) {
            ItemStack handStack = player.getMainHandStack();
            if (handStack.getItem() == Items.PAINTING) {
                handStack.decrement(1);
            }
        }

        player.sendMessage(Text.translatable("message.betterpainting.placed"), true);
    }

    public static void handleLockPainting(LockPaintingPayload payload, ServerPlayNetworking.Context context) {
        PlayerEntity player = context.player();
        World world = player.getWorld();
        PaintingEntity painting = findPaintingByUuid(world, payload.paintingUuid(), payload.pos());
        if (painting == null) return;
        PaintingData data = PaintingData.fromEntity(painting);
        if (data == null) return;
        if (payload.lock()) {
            data.setLocked(true);
            data.setLockedVariantId(payload.variantId());
        } else {
            data.setLocked(false);
            data.setLockedVariantId(null);
        }
        PaintingData.saveToEntity(painting, data);
    }

    public static void handleTransformPainting(TransformPaintingPayload payload, ServerPlayNetworking.Context context) {
        PlayerEntity player = context.player();
        World world = player.getWorld();
        PaintingEntity painting = findPaintingByUuid(world, payload.paintingUuid(), payload.pos());
        if (painting == null) return;
        PaintingData data = PaintingData.fromEntity(painting);
        if (data == null) return;
        TransformPaintingPayload.TransformType type = payload.getType();
        switch (type) {
            case ROTATE -> data.rotateClockwise();
            case MIRROR_X -> data.toggleMirrorX();
            case MIRROR_Y -> data.toggleMirrorY();
            case SET_ALL -> {
                data.setRotation(payload.rotation());
                data.setMirrorX(payload.mirrorX());
                data.setMirrorY(payload.mirrorY());
            }
        }
        PaintingData.saveToEntity(painting, data);
    }

    private static PaintingEntity findPaintingByUuid(World world, UUID uuid, BlockPos pos) {
        if (world == null) {
            return null;
        }
        for (PaintingEntity painting : world.getEntitiesByClass(PaintingEntity.class, null, entity -> true)) {
            if (painting.getUuid().equals(uuid) && painting.getBlockPos().equals(pos)) {
                return painting;
            }
        }
        return null;
    }
}