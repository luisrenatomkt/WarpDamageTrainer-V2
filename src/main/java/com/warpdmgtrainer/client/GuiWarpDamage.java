package com.warpdmgtrainer.client;

import com.warpdmgtrainer.config.ModConfig;
import com.warpdmgtrainer.core.EndReason;
import com.warpdmgtrainer.core.Fmt;
import com.warpdmgtrainer.core.RecraftType;
import com.warpdmgtrainer.core.TestManager;
import com.warpdmgtrainer.core.TestPresets;
import com.warpdmgtrainer.core.TestState;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.settings.KeyBinding;

import java.io.IOException;
import java.util.List;

/** Interface principal, desenhada com as APIs nativas do Minecraft 1.8.9 (GuiScreen). */
public class GuiWarpDamage extends GuiScreen {
    private static final int W = 330;
    private static final int H = 270;
    private static final String S = "\u00a7";

    private static final int ID_START = 1, ID_PAUSE = 2, ID_STOP = 3, ID_RESET = 4, ID_CLOSE = 5;
    private static final int ID_DMG = 10, ID_DELAY = 30, ID_RECRAFT = 50;

    private final TestManager manager;
    private final ModConfig config;
    private final KeyBinding openKey;

    private final GuiButton[] damageButtons = new GuiButton[TestPresets.DAMAGE_POINTS.length];
    private final GuiButton[] delayButtons = new GuiButton[TestPresets.DELAY_MS.length];
    private final GuiButton[] recraftButtons = new GuiButton[RecraftType.values().length];
    private GuiButton btnStart, btnPause, btnStop, btnReset, btnClose;
    private int left, top;

    public GuiWarpDamage(TestManager manager, ModConfig config, KeyBinding openKey) {
        this.manager = manager;
        this.config = config;
        this.openKey = openKey;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        left = (width - W) / 2;
        top = Math.max(0, (height - H) / 2);

        int n = damageButtons.length;
        int bw = 34, gap = 2;
        int sx = left + (W - (n * bw + (n - 1) * gap)) / 2;
        for (int i = 0; i < n; i++) {
            damageButtons[i] = new GuiButton(ID_DMG + i, sx + i * (bw + gap), top + 43, bw, 18, "");
            buttonList.add(damageButtons[i]);
        }

        int dw = 60, dgap = 4;
        int dsx = left + (W - (5 * dw + 4 * dgap)) / 2;
        for (int i = 0; i < delayButtons.length; i++) {
            int row = i / 5, col = i % 5;
            delayButtons[i] = new GuiButton(ID_DELAY + i, dsx + col * (dw + dgap), top + 76 + row * 20, dw, 18, "");
            buttonList.add(delayButtons[i]);
        }

        int rw = 104, rgap = 4;
        int rsx = left + (W - (recraftButtons.length * rw + (recraftButtons.length - 1) * rgap)) / 2;
        for (int i = 0; i < recraftButtons.length; i++) {
            recraftButtons[i] = new GuiButton(ID_RECRAFT + i, rsx + i * (rw + rgap), top + 129, rw, 18, "");
            buttonList.add(recraftButtons[i]);
        }

        btnStart = new GuiButton(ID_START, left + 6, top + 232, 102, 18, "INICIAR TESTE");
        btnPause = new GuiButton(ID_PAUSE, left + 114, top + 232, 102, 18, "PAUSAR TESTE");
        btnStop = new GuiButton(ID_STOP, left + 222, top + 232, 102, 18, "ENCERRAR TESTE");
        btnReset = new GuiButton(ID_RESET, left + 6, top + 251, 156, 17, "RESETAR ESTATÍSTICAS");
        btnClose = new GuiButton(ID_CLOSE, left + 168, top + 251, 156, 17, "FECHAR");
        buttonList.add(btnStart);
        buttonList.add(btnPause);
        buttonList.add(btnStop);
        buttonList.add(btnReset);
        buttonList.add(btnClose);
        refresh();
    }

    private void refresh() {
        boolean active = manager.isActive();
        TestState st = manager.getState();
        for (int i = 0; i < damageButtons.length; i++) {
            String label = Fmt.hearts(TestPresets.DAMAGE_POINTS[i]);
            damageButtons[i].displayString = (i == config.damageIndex ? S + "a" + S + "l" : "") + label;
            damageButtons[i].enabled = !active;
        }
        for (int i = 0; i < delayButtons.length; i++) {
            String label = Fmt.seconds(TestPresets.DELAY_MS[i]) + "s";
            delayButtons[i].displayString = (i == config.delayIndex ? S + "a" + S + "l" : "") + label;
            delayButtons[i].enabled = !active;
        }
        for (int i = 0; i < recraftButtons.length; i++) {
            RecraftType rt = RecraftType.values()[i];
            recraftButtons[i].displayString = (i == config.recraftIndex ? S + "a" + S + "l" : "") + rt.buttonLabel;
            recraftButtons[i].enabled = !active;
        }
        btnStart.enabled = !active;
        btnPause.enabled = active;
        btnPause.displayString = st == TestState.PAUSED ? "RETOMAR TESTE" : "PAUSAR TESTE";
        btnStop.enabled = active;
        btnReset.enabled = !active;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        refresh();
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        int id = button.id;
        if (id >= ID_DMG && id < ID_DMG + damageButtons.length) {
            if (!manager.isActive()) {
                config.damageIndex = id - ID_DMG;
                config.save();
            }
        } else if (id >= ID_DELAY && id < ID_DELAY + delayButtons.length) {
            if (!manager.isActive()) {
                config.delayIndex = id - ID_DELAY;
                config.save();
            }
        } else if (id >= ID_RECRAFT && id < ID_RECRAFT + recraftButtons.length) {
            if (!manager.isActive()) {
                int idx = id - ID_RECRAFT;
                config.recraftIndex = (config.recraftIndex == idx) ? -1 : idx; // clicar de novo desmarca
                config.save();
            }
        } else if (id == ID_START) {
            manager.start();
        } else if (id == ID_PAUSE) {
            manager.togglePause();
        } else if (id == ID_STOP) {
            manager.stop(EndReason.MANUAL);
        } else if (id == ID_RESET) {
            manager.resetStatistics();
        } else if (id == ID_CLOSE) {
            mc.displayGuiScreen(null);
            return;
        }
        refresh();
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == openKey.getKeyCode()) {
            mc.displayGuiScreen(null);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    /** Não pausa o jogo: o teste continua rodando com a interface aberta. */
    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private String stateLine() {
        TestState st = manager.getState();
        String c;
        String text = st.label;
        switch (st) {
            case RUNNING: c = S + "a"; break;
            case PAUSED: c = S + "e"; break;
            case FINISHED:
                c = S + "c";
                if (manager.getLastReason() != null) text += " (" + manager.getLastReason().label + ")";
                break;
            default: c = S + "7"; break;
        }
        return S + "7Estado: " + c + text + S + "7   Modo: " + S + "f" + manager.getMode().label;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawRect(left - 2, top - 2, left + W + 2, top + H + 2, 0xFF000000);
        drawRect(left, top, left + W, top + H, 0xEE161B22);
        drawRect(left, top, left + W, top + 18, 0xFF1B5E20);
        drawCenteredString(fontRendererObj, S + "lWARP DAMAGE TRAINER", left + W / 2, top + 5, 0xFFFFFF);

        drawString(fontRendererObj, stateLine(), left + 8, top + 22, 0xFFFFFF);

        int dmgPts = TestPresets.DAMAGE_POINTS[config.damageIndex];
        int delayMs = TestPresets.DELAY_MS[config.delayIndex];
        String hearts = Fmt.hearts(dmgPts);
        drawString(fontRendererObj, S + "7Dano por golpe: " + S + "e" + hearts
                + (dmgPts == 2 ? " coração" : " corações") + S + "7 (" + dmgPts + " pontos de vida)",
                left + 8, top + 33, 0xFFFFFF);
        drawString(fontRendererObj, S + "7Delay entre golpes: " + S + "e" + Fmt.seconds(delayMs) + " s"
                + S + "7 (" + delayMs + " ms)", left + 8, top + 66, 0xFFFFFF);

        String recraftLine;
        if (config.recraftIndex >= 0) {
            RecraftType rt = RecraftType.values()[config.recraftIndex];
            recraftLine = S + "7Recraft: " + S + "e" + rt.label + S + "7 (" + rt.detail + ") + sopas";
        } else {
            recraftLine = S + "7Recraft: " + S + "fnenhum" + S + "7 (clique para escolher; clique de novo para limpar)";
        }
        drawString(fontRendererObj, fontRendererObj.trimStringToWidth(recraftLine, W - 16), left + 8, top + 119, 0xFFFFFF);

        int lx = left + 8, rx = left + 172;
        int y0 = top + 152;
        long elapsed = manager.getElapsedMs();
        drawString(fontRendererObj, S + "7Tempo: " + S + "f" + Fmt.duration(elapsed), lx, y0, 0xFFFFFF);
        drawString(fontRendererObj, S + "7Golpes recebidos: " + S + "f" + manager.getLanded(), lx, y0 + 10, 0xFFFFFF);
        drawString(fontRendererObj, S + "7Golpes bloqueados: " + S + "f" + manager.getBlocked(), lx, y0 + 20, 0xFFFFFF);
        float hp = manager.getCurrentHealth();
        drawString(fontRendererObj, S + "7Vida: " + S + "f" + Fmt.dec1(hp) + "/" + Fmt.dec1(manager.getMaxHealth())
                + S + "7 (" + Fmt.dec1(hp / 2.0) + " cor.)", lx, y0 + 30, 0xFFFFFF);

        drawString(fontRendererObj, S + "7Melhor tempo: " + S + "f" + Fmt.duration(manager.getBestAllTimeMs()), rx, y0, 0xFFFFFF);
        drawString(fontRendererObj, S + "7Melhor (sessão): " + S + "f" + Fmt.duration(manager.getBestSessionMs()), rx, y0 + 10, 0xFFFFFF);
        double req = manager.getRequestedPoints();
        String reqText = Double.isNaN(req) ? "n/d" : Fmt.dec1(req / 2.0) + " cor.";
        drawString(fontRendererObj, S + "7Dano config.: " + S + "f" + reqText, rx, y0 + 20, 0xFFFFFF);
        drawString(fontRendererObj, S + "7Dano registrado: " + S + "f" + Fmt.dec1(manager.getAppliedPoints() / 2.0) + " cor.",
                rx, y0 + 30, 0xFFFFFF);

        String warn = manager.getWarning();
        int wy = top + 192;
        if (!warn.isEmpty()) {
            List<String> lines = fontRendererObj.listFormattedStringToWidth(warn, W - 16);
            for (int i = 0; i < lines.size() && i < 2; i++) {
                drawString(fontRendererObj, lines.get(i), lx, wy + i * 9, 0xFFAA00);
            }
        }
        if (manager.getBlockedByInvulnerability() > 0 || manager.getReduced() > 0 || manager.getSkippedSlots() > 0 || manager.getItemsRemoved() > 0) {
            String extra = "Invuln.: " + manager.getBlockedByInvulnerability()
                    + " | Reduz.: " + manager.getReduced() + " | Desc. FPS: " + manager.getSkippedSlots()
                    + " | Itens removidos: " + manager.getItemsRemoved();
            drawString(fontRendererObj, fontRendererObj.trimStringToWidth(extra, W - 16), lx, top + 210, 0xAAAAAA);
        }
        String status = manager.getStatusMessage();
        if (status != null && !status.isEmpty()) {
            drawString(fontRendererObj, fontRendererObj.trimStringToWidth(status, W - 16), lx, top + 219, 0xFFFF55);
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
