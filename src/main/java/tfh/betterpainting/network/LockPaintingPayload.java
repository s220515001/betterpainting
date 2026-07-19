package tfh.betterpainting.network;

import tfh.betterpainting.Betterpainting;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

public record LockPaintingPayload(
        UUID paintingUuid,
        BlockPos pos,
        boolean lock,
        Identifier variantId
) implements CustomPayload {
    public static final CustomPayload.Id<LockPaintingPayload> ID =
            new CustomPayload.Id<>(Betterpainting.id("lock_painting"));

    public static final PacketCodec<PacketByteBuf, LockPaintingPayload> CODEC =
            PacketCodec.tuple(
                    PacketCodecs.STRING.xmap(UUID::fromString, UUID::toString), LockPaintingPayload::paintingUuid,
                    BlockPos.PACKET_CODEC, LockPaintingPayload::pos,
                    PacketCodecs.BOOL, LockPaintingPayload::lock,
                    Identifier.PACKET_CODEC, LockPaintingPayload::variantId,
                    LockPaintingPayload::new
            );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}