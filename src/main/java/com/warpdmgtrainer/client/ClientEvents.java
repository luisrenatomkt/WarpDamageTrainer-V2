package com.warpdmgtrainer.client;

import com.warpdmgtrainer.config.ModConfig;
import com.warpdmgtrainer.core.TestManager;
import com.warpdmgtrainer.net.ServerBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.ChatComponentText;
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

    public ClientEvents(TestManager manager, ModConfig config) {
        this.manager = manager;
        this.config = config;
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        manager.onClientTick();

        Minecraft mc = Minecraft.getMinecraft();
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
