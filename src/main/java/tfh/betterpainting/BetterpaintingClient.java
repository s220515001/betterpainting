package tfh.betterpainting;

import tfh.betterpainting.callback.PaintingTooltipHandler;
import tfh.betterpainting.screen.PaintingsSelectionScreen;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.MinecraftClient;

public class BetterpaintingClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        PaintingTooltipHandler.register();
    }

    public static void openPaintingSelectionScreen() {
        MinecraftClient.getInstance().setScreen(new PaintingsSelectionScreen());
    }
}