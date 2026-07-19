package tfh.betterpainting.network;

import tfh.betterpainting.Betterpainting;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

public record TransformPaintingPayload(
        UUID paintingUuid,
        BlockPos pos,
        int typeOrdinal,
        int rotation,
        boolean mirrorX,
        boolean mirrorY
) implements CustomPayload {
    public static final CustomPayload.Id<TransformPaintingPayload> ID =
            new CustomPayload.Id<>(Betterpainting.id("transform_painting"));

    public static final PacketCodec<PacketByteBuf, TransformPaintingPayload> CODEC =
            PacketCodec.tuple(
                    PacketCodecs.STRING.xmap(UUID::fromString, UUID::toString), TransformPaintingPayload::paintingUuid,
                    BlockPos.PACKET_CODEC, TransformPaintingPayload::pos,
                    PacketCodecs.INTEGER, TransformPaintingPayload::typeOrdinal,
                    PacketCodecs.INTEGER, TransformPaintingPayload::rotation,
                    PacketCodecs.BOOL, TransformPaintingPayload::mirrorX,
                    PacketCodecs.BOOL, TransformPaintingPayload::mirrorY,
                    TransformPaintingPayload::new
            );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public TransformType getType() {
        return TransformType.values()[typeOrdinal];
    }

    public enum TransformType {
        ROTATE,
        MIRROR_X,
        MIRROR_Y,
        SET_ALL
    }
}