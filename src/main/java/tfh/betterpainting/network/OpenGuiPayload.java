package tfh.betterpainting.network;

import tfh.betterpainting.Betterpainting;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

public record OpenGuiPayload() implements CustomPayload {
    public static final CustomPayload.Id<OpenGuiPayload> ID =
            new CustomPayload.Id<>(Betterpainting.id("open_gui"));

    public static final PacketCodec<PacketByteBuf, OpenGuiPayload> CODEC =
            PacketCodec.unit(new OpenGuiPayload());

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}