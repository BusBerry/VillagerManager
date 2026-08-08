package com.villagermanager.network;

import com.villagermanager.VillagerManager;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record VillagerJournalPayload(
        String json
) implements CustomPacketPayload {

    public static final Identifier ID =
            Identifier.fromNamespaceAndPath(
                    VillagerManager.MOD_ID,
                    "villager_journal"
            );

    public static final Type<VillagerJournalPayload> TYPE =
            new Type<>(ID);

    public static final StreamCodec<
            RegistryFriendlyByteBuf,
            VillagerJournalPayload
            > CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.stringUtf8(1_000_000),
                    VillagerJournalPayload::json,
                    VillagerJournalPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}