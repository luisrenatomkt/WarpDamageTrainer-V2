package com.warpdmgtrainer.client;

import com.warpdmgtrainer.config.ModConfig;
import com.warpdmgtrainer.core.TestManager;
import com.warpdmgtrainer.net.ServerBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGameOver;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import org.lwjgl.input.Keyboard;

/** Teclas, ticks e eventos de conexão. Registrado uma única vez em cada barramento de eventos. */
public class ClientEvents {
    public static final KeyBinding KEY_OPEN =
            new KeyBinding("key.warpdmgtrainer.open", Keyboard.KEY_K, "key.categories.warpdmgtrainer");
    public static final KeyBinding KEY_HUD =
            new KeyBinding("key.warpdmgtrainer.hud", Keyboard.KEY_J, "key.categories.warpdmgtrainer");

    private final TestManager manager;
    private final ModConfig config;
    private int respawnWatchTicks = 0;

    public ClientEvents(TestManager manager, ModConfig config) {
        this.manager = manager;
        this.config = config;
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        manager.onClientTick();

        Minecraft mc = Minecraft.getMinecraft();
        watchRespawn(mc);
        while (KEY_OPEN.isPressed()) {
            if (mc.theWorld != null && mc.thePlayer != null && mc.currentScreen == null) {
                mc.displayGuiScreen(new GuiWarpDamage(manager, config, KEY_OPEN));
            }
        }
        while (KEY_HUD.isPressed()) {
            config.hudEnabled = !config.hudEnabled;
            config.save();
            if (mc.thePlayer != null) {
                mc.thePlayer.addChatMessage(new ChatComponentText("\u00a76[Warp Damage] \u00a7fHUD "
                        + (config.hudEnabled ? "ativado." : "desativado.")));
            }
        }
    }

    /**
     * Renascimento automático: durante um teste do Warp Damage, a tela "Morreste!" não aparece;
     * o mod envia o mesmo pedido de respawn que o botão "Renascer" enviaria. Fora do teste nada muda.
     */
    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        if (!(event.gui instanceof GuiGameOver)) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || !manager.shouldSkipDeathScreen()) return;
        event.setCanceled(true);
        manager.onDeathScreenSkipped();
        mc.thePlayer.respawnPlayer();
        respawnWatchTicks = 60;
    }

    /** Segurança: se o respawn não acontecer em 3 s, repete o pedido e, por fim, deixa a tela normal aparecer. */
    private void watchRespawn(Minecraft mc) {
        if (respawnWatchTicks <= 0) return;
        if (mc.thePlayer == null || mc.thePlayer.getHealth() > 0.0F) {
            respawnWatchTicks = 0; // renasceu
            return;
        }
        respawnWatchTicks--;
        if (respawnWatchTicks == 40 || respawnWatchTicks == 20) {
            mc.thePlayer.respawnPlayer();
        } else if (respawnWatchTicks == 0) {
            mc.displayGuiScreen(null); // jogador morto + nenhuma tela = o jogo abre a tela de morte normal
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        manager.onRenderTick();
    }

    @SubscribeEvent
    public void onConnected(FMLNetworkEvent.ClientConnectedToServerEvent event) {
        ServerBridge.reset();
    }

    @SubscribeEvent
    public void onDisconnected(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        manager.onDisconnect();
        ServerBridge.reset();
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.world.isRemote) manager.onDisconnect();
    }
}
