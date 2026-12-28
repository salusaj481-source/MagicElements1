package mm;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record Act(int kind, int val) implements CustomPayload {
    public static final CustomPayload.Id<Act> ID = new CustomPayload.Id<>(Mod.id("act"));
    public static final PacketCodec<RegistryByteBuf, Act> CODEC = PacketCodec.tuple(PacketCodecs.VAR_INT, Act::kind, PacketCodecs.VAR_INT, Act::val, Act::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
