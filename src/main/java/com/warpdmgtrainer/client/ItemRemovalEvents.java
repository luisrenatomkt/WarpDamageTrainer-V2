package com.warpdmgtrainer.client;

import com.warpdmgtrainer.core.ItemRemovalGate;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Remoção de itens largados pelo jogador (tecla Q, Ctrl+Q, soltar fora do inventário etc.).
 *
 * Só atua no servidor integrado (single-player): lá o cliente É a autoridade. Em servidores
 * multiplayer o portão nunca é ativado e nenhum drop é alterado.
 *
 * ItemTossEvent é disparado ANTES de o item entrar no mundo; cancelá-lo faz o item nunca
 * existir como entidade (sem acúmulo, sem duplicação, inventário intocado). Drops de morte
 * não passam por este evento e, além disso, o portão é fechado na morte.
 */
public class ItemRemovalEvents {
    private final ItemRemovalGate gate;

    public ItemRemovalEvents(ItemRemovalGate gate) {
        this.gate = gate;
    }

    @SubscribeEvent
    public void onItemToss(ItemTossEvent event) {
        EntityPlayer player = event.player;
        if (player == null || player.worldObj.isRemote) return; // só o servidor cria/remove entidades
        boolean alive = player.getHealth() > 0.0F && !player.isDead;
        if (gate.shouldRemoveToss(player.getUniqueID(), alive)) {
            event.setCanceled(true);
        }
    }

    /** Desativa a remoção no instante da morte, na thread do servidor. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onPlayerDeath(LivingDeathEvent event) {
        if (event.entityLiving instanceof EntityPlayer && !event.entityLiving.worldObj.isRemote) {
            gate.onPlayerDeath(event.entityLiving.getUniqueID());
        }
    }
}
