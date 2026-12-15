package com.warpdmgtrainer.client;

import com.warpdmgtrainer.config.ModConfig;
import com.warpdmgtrainer.core.Fmt;
import com.warpdmgtrainer.core.TestManager;
import com.warpdmgtrainer.core.TestState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** HUD opcional exibido enquanto o teste está em execução ou pausado. */
public class HudRenderer {
    private static final String S = "\u00a7";

    private final TestManager manager;
    private final ModConfig config;

    public HudRenderer(TestManager manager, ModConfig config) {
        this.manager = manager;
        this.config = config;
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        if (!config.hudEnabled || !manager.isActive()) return;

        Minecraft mc = Minecraft.getMinecraft();
        FontRenderer fr = mc.fontRendererObj;
        String stateText = manager.getState() == TestState.PAUSED ? S + "ePAUSADO" : S + "aEM EXECUÇÃO";
        boolean itemLine = manager.isItemRemovalActive();
        String[] lines = new String[itemLine ? 6 : 5];
        String[] base = new String[] {
                S + "l" + S + "6WARP DAMAGE " + S + "r" + stateText,
                S + "7Tempo: " + S + "f" + Fmt.duration(manager.getElapsedMs()),
                S + "7Golpes: " + S + "f" + manager.getLanded() + S + "7  Bloq.: " + S + "f" + manager.getBlocked(),
                S + "7Dano: " + S + "f" + Fmt.hearts(manager.getRunDamagePoints()) + " cor." + S + "7 / " + S + "f"
                        + Fmt.seconds(manager.getRunDelayMs()) + " s",
                S + "7Registrado: " + S + "f" + Fmt.dec1(manager.getAppliedPoints() / 2.0) + " cor."
        };
        System.arraycopy(base, 0, lines, 0, base.length);
        if (itemLine) lines[5] = S + "7Itens removidos: " + S + "f" + manager.getItemsRemoved();
        int x = config.hudX, y = config.hudY;
        int w = 0;
        for (String l : lines) w = Math.max(w, fr.getStringWidth(l));
        Gui.drawRect(x - 2, y - 2, x + w + 2, y + lines.length * 10 + 1, 0x90000000);
        for (int i = 0; i < lines.length; i++) {
            fr.drawStringWithShadow(lines[i], x, y + i * 10, 0xFFFFFF);
        }
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
