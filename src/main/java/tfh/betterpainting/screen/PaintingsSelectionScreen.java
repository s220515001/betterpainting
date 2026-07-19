package tfh.betterpainting.screen;

import tfh.betterpainting.network.SelectPaintingPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.decoration.painting.PaintingVariant;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PaintingsSelectionScreen extends Screen {
    private static final int PREVIEW_SIZE = 48;
    private static final int MARGIN = 8;

    private Map<String, List<VariantEntry>> variantsBySize;
    private int scrollOffset = 0;
    private int maxScroll = 0;
    private boolean initialized = false;

    private BlockPos targetPos;
    private Direction targetFacing;
    private int currentRotation = 0;
    private boolean mirrorX = false;
    private boolean mirrorY = false;

    private final List<ButtonWidget> buttons = new ArrayList<>();

    public PaintingsSelectionScreen() {
        super(Text.translatable("gui.betterpainting.title"));
        this.targetPos = getTargetPos();
        this.targetFacing = getTargetFacing();
    }

    @Override
    protected void init() {
        super.init();
        if (!initialized) {
            loadVariants();
            initialized = true;
        }
        int buttonY = this.height - 40;

        ButtonWidget rotateBtn = ButtonWidget.builder(
                Text.translatable("gui.betterpainting.button.rotate"),
                button -> this.currentRotation = (this.currentRotation + 90) % 360
        ).dimensions(10, buttonY, 100, 20).build();
        buttons.add(rotateBtn);

        ButtonWidget mirrorXBtn = ButtonWidget.builder(
                Text.translatable("gui.betterpainting.button.mirror_x"),
                button -> this.mirrorX = !this.mirrorX
        ).dimensions(120, buttonY, 100, 20).build();
        buttons.add(mirrorXBtn);

        ButtonWidget mirrorYBtn = ButtonWidget.builder(
                Text.translatable("gui.betterpainting.button.mirror_y"),
                button -> this.mirrorY = !this.mirrorY
        ).dimensions(230, buttonY, 100, 20).build();
        buttons.add(mirrorYBtn);

        ButtonWidget resetBtn = ButtonWidget.builder(
                Text.translatable("gui.betterpainting.button.reset"),
                button -> {
                    this.currentRotation = 0;
                    this.mirrorX = false;
                    this.mirrorY = false;
                }
        ).dimensions(340, buttonY, 80, 20).build();
        buttons.add(resetBtn);

        ButtonWidget cancelBtn = ButtonWidget.builder(
                Text.translatable("gui.betterpainting.button.cancel"),
                button -> this.close()
        ).dimensions(this.width - 70, 10, 60, 20).build();
        buttons.add(cancelBtn);
    }

    private void loadVariants() {
        this.variantsBySize = new HashMap<>();
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) return;
        var registry = client.world.getRegistryManager().get(RegistryKeys.PAINTING_VARIANT);

        for (var entry : registry.streamEntries().toList()) {
            PaintingVariant variant = entry.value();
            if (entry.getKey().isEmpty()) continue;
            Identifier id = entry.getKey().get().getValue();
            String sizeKey = variant.width() + "x" + variant.height();
            this.variantsBySize.computeIfAbsent(sizeKey, k -> new ArrayList<>())
                    .add(new VariantEntry(id, variant));
        }

        List<String> sortedKeys = new ArrayList<>(this.variantsBySize.keySet());
        sortedKeys.sort((a, b) -> {
            String[] partsA = a.split("x");
            String[] partsB = b.split("x");
            int areaA = Integer.parseInt(partsA[0]) * Integer.parseInt(partsA[1]);
            int areaB = Integer.parseInt(partsB[0]) * Integer.parseInt(partsB[1]);
            return Integer.compare(areaA, areaB);
        });
        Map<String, List<VariantEntry>> sortedMap = new HashMap<>();
        for (String key : sortedKeys) {
            sortedMap.put(key, this.variantsBySize.get(key));
        }
        this.variantsBySize = sortedMap;

        int totalHeight = calculateTotalHeight();
        int availableHeight = this.height - 100;
        this.maxScroll = Math.max(0, totalHeight - availableHeight);
    }

    private int calculateTotalHeight() {
        int y = 0;
        for (Map.Entry<String, List<VariantEntry>> entry : this.variantsBySize.entrySet()) {
            y += 20;
            List<VariantEntry> variants = entry.getValue();
            int cols = Math.max(1, (this.width - 20) / (PREVIEW_SIZE + MARGIN));
            int rows = (variants.size() + cols - 1) / cols;
            y += rows * (PREVIEW_SIZE + MARGIN) + MARGIN;
        }
        return y;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);

        int y = 10 - this.scrollOffset;
        context.drawText(this.textRenderer, Text.translatable("gui.betterpainting.title"), 10, y, 0xFFFFFF, true);
        y += 16;
        String transformText = Text.translatable("gui.betterpainting.transform",
                this.currentRotation,
                this.mirrorX ? "X" : "",
                this.mirrorY ? "Y" : ""
        ).getString();
        context.drawText(this.textRenderer, transformText, 10, y, 0xAAAAAA, true);
        y += 20;

        for (Map.Entry<String, List<VariantEntry>> entry : this.variantsBySize.entrySet()) {
            String sizeKey = entry.getKey();
            List<VariantEntry> variants = entry.getValue();
            if (y > this.height || y + 20 < 0) {
                int cols = Math.max(1, (this.width - 20) / (PREVIEW_SIZE + MARGIN));
                int rows = (variants.size() + cols - 1) / cols;
                y += rows * (PREVIEW_SIZE + MARGIN) + MARGIN + 20;
                continue;
            }
            context.drawText(this.textRenderer, "§l" + sizeKey + " (" + variants.size() + ")", 10, y, 0xFFAA00, true);
            y += 16;
            int cols = Math.max(1, (this.width - 20) / (PREVIEW_SIZE + MARGIN));
            int row = 0;
            for (int i = 0; i < variants.size(); i++) {
                VariantEntry ve = variants.get(i);
                int col = i % cols;
                row = i / cols;
                int drawX = 10 + col * (PREVIEW_SIZE + MARGIN);
                int drawY = y + row * (PREVIEW_SIZE + MARGIN);
                if (drawY > this.height || drawY + PREVIEW_SIZE < 0) continue;
                boolean isHovering = isHovering(mouseX, mouseY, drawX, drawY, PREVIEW_SIZE, PREVIEW_SIZE);
                int borderColor = isHovering ? 0xFFFFFFFF : 0xFF333333;
                context.fill(drawX - 2, drawY - 2, drawX + PREVIEW_SIZE + 2, drawY + PREVIEW_SIZE + 2, borderColor);
                context.fill(drawX, drawY, drawX + PREVIEW_SIZE, drawY + PREVIEW_SIZE, 0xFF222222);

                Identifier textureId = getPaintingTexture(ve.variant);
                if (textureId != null) {
                    int texWidth = ve.variant.width();
                    int texHeight = ve.variant.height();
                    int maxDim = Math.max(texWidth, texHeight);
                    if (maxDim > 0) {
                        int drawW = (int)(PREVIEW_SIZE * texWidth / (float)maxDim * 0.8f);
                        int drawH = (int)(PREVIEW_SIZE * texHeight / (float)maxDim * 0.8f);
                        int offsetX = (PREVIEW_SIZE - drawW) / 2;
                        int offsetY = (PREVIEW_SIZE - drawH) / 2;
                        context.drawTexture(textureId, drawX + offsetX, drawY + offsetY, 0, 0, drawW, drawH, drawW, drawH);
                    }
                } else {
                    context.drawText(this.textRenderer, "?", drawX + PREVIEW_SIZE / 2 - 4, drawY + PREVIEW_SIZE / 2 - 4, 0xFFFFFF, false);
                }
                String sizeLabel = ve.variant.width() + "×" + ve.variant.height();
                context.drawText(this.textRenderer, sizeLabel, drawX + 2, drawY + PREVIEW_SIZE - 12, 0x888888, true);
            }
            y += (row + 1) * (PREVIEW_SIZE + MARGIN) + MARGIN;
        }
        context.drawText(this.textRenderer, Text.translatable("gui.betterpainting.hint"), 10, this.height - 60, 0x666666, true);

        for (ButtonWidget button : buttons) {
            button.render(context, mouseX, mouseY, delta);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (ButtonWidget btn : buttons) {
            if (btn.isMouseOver(mouseX, mouseY)) {
                btn.mouseClicked(mouseX, mouseY, button);
                return true;
            }
        }

        if (button != 0) return false;
        int y = 10 - this.scrollOffset + 16 + 20 + 16;
        for (Map.Entry<String, List<VariantEntry>> entry : this.variantsBySize.entrySet()) {
            List<VariantEntry> variants = entry.getValue();
            int cols = Math.max(1, (this.width - 20) / (PREVIEW_SIZE + MARGIN));
            for (int i = 0; i < variants.size(); i++) {
                VariantEntry ve = variants.get(i);
                int col = i % cols;
                int row = i / cols;
                int drawX = 10 + col * (PREVIEW_SIZE + MARGIN);
                int drawY = y + row * (PREVIEW_SIZE + MARGIN);
                if (isHovering((int)mouseX, (int)mouseY, drawX, drawY, PREVIEW_SIZE, PREVIEW_SIZE)) {
                    placePainting(ve);
                    return true;
                }
            }
            int rows = (variants.size() + cols - 1) / cols;
            y += rows * (PREVIEW_SIZE + MARGIN) + MARGIN + 20;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void placePainting(VariantEntry entry) {
        if (this.targetPos == null || this.targetFacing == null) {
            this.close();
            return;
        }
        SelectPaintingPayload payload = new SelectPaintingPayload(
                entry.id, this.targetPos, this.targetFacing,
                this.currentRotation, this.mirrorX, this.mirrorY
        );
        ClientPlayNetworking.send(payload);
        this.close();
    }

    private Identifier getPaintingTexture(PaintingVariant variant) {
        Identifier assetId = variant.assetId();
        if (assetId != null) {
            return assetId.withPath(path -> "textures/painting/" + path + ".png");
        }
        return null;
    }

    private BlockPos getTargetPos() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.crosshairTarget != null && client.crosshairTarget.getType() == HitResult.Type.BLOCK) {
            BlockHitResult hit = (BlockHitResult) client.crosshairTarget;
            return hit.getBlockPos();
        }
        return null;
    }

    private Direction getTargetFacing() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.crosshairTarget != null && client.crosshairTarget.getType() == HitResult.Type.BLOCK) {
            BlockHitResult hit = (BlockHitResult) client.crosshairTarget;
            return hit.getSide();
        }
        return Direction.NORTH;
    }

    private boolean isHovering(int mouseX, int mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        this.scrollOffset = (int) Math.max(0, Math.min(this.maxScroll, this.scrollOffset - verticalAmount * 20));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            this.close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        MinecraftClient.getInstance().setScreen(null);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static class VariantEntry {
        final Identifier id;
        final PaintingVariant variant;
        VariantEntry(Identifier id, PaintingVariant variant) {
            this.id = id;
            this.variant = variant;
        }
    }
}