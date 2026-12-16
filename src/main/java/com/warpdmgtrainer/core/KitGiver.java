package com.warpdmgtrainer.core;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;

import java.util.UUID;

/**
 * Entrega o kit de recraft + sopas direto no inventário, na thread do servidor integrado
 * (o servidor é quem manda no inventário). Só usado no treino local.
 * ATENÇÃO: substitui o conteúdo dos slots do kit (menos o slot 0 da hotbar e as peças de armadura).
 */
public final class KitGiver {
    private KitGiver() {}

    public static void give(final MinecraftServer server, final UUID playerId, final RecraftType type) {
        server.addScheduledTask(new Runnable() {
            @Override
            public void run() {
                apply(server, playerId, type);
            }
        });
    }

    private static void apply(MinecraftServer server, UUID playerId, RecraftType type) {
        EntityPlayerMP p = server.getConfigurationManager().getPlayerByUUID(playerId);
        if (p == null || p.getHealth() <= 0.0F) return;
        for (int slot = 0; slot < KitLayout.SLOT_COUNT; slot++) {
            KitLayout.Role role = KitLayout.roleFor(slot, type);
            if (role == KitLayout.Role.KEEP) continue;
            p.inventory.setInventorySlotContents(slot, stackFor(role, type));
        }
        p.inventoryContainer.detectAndSendChanges();
    }

    private static ItemStack stackFor(KitLayout.Role role, RecraftType type) {
        switch (role) {
            case BOWL:
                return new ItemStack(Items.bowl, 64);
            case INGREDIENT_A:
                switch (type) {
                    case MUSHROOM: return new ItemStack(Blocks.red_mushroom, 64);
                    case CACTUS: return new ItemStack(Blocks.cactus, 64);
                    default: return new ItemStack(Items.dye, 64, 3); // 3 = cocoa beans
                }
            case INGREDIENT_B:
                return new ItemStack(Blocks.brown_mushroom, 64);
            default:
                return new ItemStack(Items.mushroom_stew, 1); // sopa empilha até 1 no 1.8.9
        }
    }
}
