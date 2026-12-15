package com.warpdmgtrainer;

import com.warpdmgtrainer.client.ClientEvents;
import com.warpdmgtrainer.client.HudRenderer;
import com.warpdmgtrainer.client.ItemRemovalEvents;
import com.warpdmgtrainer.config.ModConfig;
import com.warpdmgtrainer.core.TestManager;
import com.warpdmgtrainer.net.ServerBridge;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

@Mod(modid = WarpDamageTrainer.MODID, name = WarpDamageTrainer.NAME, version = WarpDamageTrainer.VERSION,
        clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]", acceptableRemoteVersions = "*")
public class WarpDamageTrainer {
    public static final String MODID = "warpdmgtrainer";
    public static final String NAME = "Warp Damage Trainer";
    public static final String VERSION = "1.1.0";

    private ModConfig config;
    private TestManager manager;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        config = new ModConfig(event.getSuggestedConfigurationFile());
        config.load();
        ServerBridge.init();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        manager = new TestManager(config);
        ClientEvents events = new ClientEvents(manager, config);
        HudRenderer hud = new HudRenderer(manager, config);

        ClientRegistry.registerKeyBinding(ClientEvents.KEY_OPEN);
        ClientRegistry.registerKeyBinding(ClientEvents.KEY_HUD);

        // Cada objeto é registrado uma única vez em cada barramento (sem listeners duplicados).
        FMLCommonHandler.instance().bus().register(events);   // ticks e eventos de rede (FML)
        MinecraftForge.EVENT_BUS.register(events);            // WorldEvent
        MinecraftForge.EVENT_BUS.register(hud);               // RenderGameOverlayEvent
        MinecraftForge.EVENT_BUS.register(new ItemRemovalEvents(manager.getItemGate())); // ItemTossEvent / LivingDeathEvent
    }
}
