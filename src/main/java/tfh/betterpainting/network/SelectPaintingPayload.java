package tfh.betterpainting.network;

import tfh.betterpainting.Betterpainting;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public record SelectPaintingPayload(
        Identifier variantId,
        BlockPos pos,
        Direction facing,
        int rotation,
        boolean mirrorX,
        boolean mirrorY
) implements CustomPayload {
    public static final CustomPayload.Id<SelectPaintingPayload> ID =
            new CustomPayload.Id<>(Betterpainting.id("select_painting"));

    public static final PacketCodec<PacketByteBuf, SelectPaintingPayload> CODEC =
            PacketCodec.tuple(
                    Identifier.PACKET_CODEC, SelectPaintingPayload::variantId,
                    BlockPos.PACKET_CODEC, SelectPaintingPayload::pos,
                    Direction.PACKET_CODEC, SelectPaintingPayload::facing,
                    PacketCodecs.INTEGER, SelectPaintingPayload::rotation,
                    PacketCodecs.BOOL, SelectPaintingPayload::mirrorX,
                    PacketCodecs.BOOL, SelectPaintingPayload::mirrorY,
                    SelectPaintingPayload::new
            );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}