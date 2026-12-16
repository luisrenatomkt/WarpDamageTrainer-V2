package com.warpdmgtrainer.core;

import com.warpdmgtrainer.config.ModConfig;
import com.warpdmgtrainer.net.ServerBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.ChatComponentText;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Gerenciador do teste de resistência. Todo o estado é acessado na thread do cliente;
 * a única ponte entre threads é a fila de resultados (ConcurrentLinkedQueue) preenchida pelo servidor integrado.
 */
public class TestManager {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ModConfig config;
    private final HitScheduler scheduler = new HitScheduler();
    private final ItemRemovalGate itemGate = new ItemRemovalGate();
    private final DeathScreenPolicy deathPolicy = new DeathScreenPolicy();
    private final Queue<HitResult> results = new ConcurrentLinkedQueue<HitResult>();

    private TestState state = TestState.IDLE;
    private TestMode mode = TestMode.LOCAL;
    private EndReason lastReason = null;
    private volatile int sessionId = 0;
    private String statusMessage = "";

    private long lastNanos = System.nanoTime();
    private long activeNanos = 0L;
    private long startEpochMs = 0L;

    private int runDamagePoints = 0;
    private int runDelayMs = 0;
    private int landed = 0;
    private int blocked = 0;
    private int blockedByInvulnerability = 0;
    private int reduced = 0;
    private double requestedPoints = 0.0;
    private double appliedPoints = 0.0;
    private int bestSessionMs = 0;

    private EntityPlayer trackedPlayer = null;
    private float trackedHealth = -1F;

    public TestManager(ModConfig config) {
        this.config = config;
    }

    // ------------------------------------------------------------------ controle

    public boolean isActive() {
        return state == TestState.RUNNING || state == TestState.PAUSED;
    }

    public TestMode previewMode() {
        if (mc.isSingleplayer() && mc.getIntegratedServer() != null) return TestMode.LOCAL;
        return ServerBridge.isAuthorized() ? TestMode.SERVER : TestMode.MONITOR;
    }

    public void start() {
        if (isActive()) return;
        EntityPlayerSP p = mc.thePlayer;
        if (mc.theWorld == null || p == null) {
            statusMessage = "Entre em um mundo antes de iniciar o teste.";
            return;
        }
        if (p.getHealth() <= 0.0F || p.isDead) {
            statusMessage = "O jogador está morto. Renasça antes de iniciar o teste.";
            return;
        }
        if (p.isSpectator()) {
            statusMessage = "O modo espectador não permite receber dano. O teste precisa de condições que permitam receber dano.";
            return;
        }
        if (p.capabilities.disableDamage) {
            statusMessage = "O modo de jogo atual (criativo) não permite receber dano. O teste precisa de condições que permitam receber dano.";
            return;
        }

        mode = previewMode();
        runDamagePoints = TestPresets.DAMAGE_POINTS[config.damageIndex];
        runDelayMs = TestPresets.DELAY_MS[config.delayIndex];
        scheduler.configure(runDelayMs);
        scheduler.restart();

        landed = 0;
        blocked = 0;
        blockedByInvulnerability = 0;
        reduced = 0;
        requestedPoints = 0.0;
        appliedPoints = 0.0;
        activeNanos = 0L;
        lastNanos = System.nanoTime();
        startEpochMs = System.currentTimeMillis();
        lastReason = null;
        trackedPlayer = null;
        trackedHealth = -1F;
        sessionId++;
        results.clear();
        deathPolicy.onTestStarted();
        state = TestState.RUNNING;

        // Remoção de itens dropados: somente no treino local, onde o servidor integrado é o seu próprio.
        if (mode == TestMode.LOCAL) {
            itemGate.activate(p.getUniqueID());
        } else {
            itemGate.deactivate();
            itemGate.resetCount();
        }

        // Kit de recraft + sopas (somente treino local: o servidor integrado é a autoridade sobre o inventário).
        String kitNote = "";
        if (config.recraftIndex >= 0 && config.recraftIndex < RecraftType.values().length) {
            RecraftType rt = RecraftType.values()[config.recraftIndex];
            IntegratedServer srv = mc.getIntegratedServer();
            if (mode == TestMode.LOCAL && srv != null) {
                KitGiver.give(srv, p.getUniqueID(), rt);
                kitNote = " Recraft " + rt.label + " + sopas no inventário.";
                p.addChatMessage(new ChatComponentText("\u00a76[Warp Damage] \u00a7fRecraft " + rt.label
                        + " + sopas entregues ao inventário."));
            } else {
                kitNote = " Recraft só no treino local.";
            }
        }

        if (mode == TestMode.SERVER) ServerBridge.sendStart(runDamagePoints, runDelayMs);
        statusMessage = "Teste iniciado (" + mode.label + ")." + kitNote;
    }

    public void togglePause() {
        if (state == TestState.RUNNING) {
            state = TestState.PAUSED;
            if (mode == TestMode.SERVER) ServerBridge.sendStop();
            statusMessage = "Teste pausado.";
        } else if (state == TestState.PAUSED) {
            state = TestState.RUNNING;
            lastNanos = System.nanoTime();
            trackedHealth = -1F;
            if (mode == TestMode.SERVER) ServerBridge.sendStart(runDamagePoints, runDelayMs);
            statusMessage = "Teste retomado.";
        }
    }

    public void stop(EndReason reason) {
        if (isActive()) finish(reason);
    }

    public void resetStatistics() {
        if (isActive()) {
            statusMessage = "Encerre o teste antes de resetar as estatísticas.";
            return;
        }
        landed = 0;
        blocked = 0;
        blockedByInvulnerability = 0;
        reduced = 0;
        requestedPoints = 0.0;
        appliedPoints = 0.0;
        activeNanos = 0L;
        bestSessionMs = 0;
        itemGate.resetCount();
        lastReason = null;
        state = TestState.IDLE;
        config.bestTimeMs = 0;
        config.totalRuns = 0;
        config.history.clear();
        config.save();
        statusMessage = "Estatísticas resetadas.";
    }

    private void finish(EndReason reason) {
        itemGate.deactivate(); // primeiro de tudo: qualquer fim de teste (morte, manual, interrupção) devolve os drops ao normal
        int durationMs = (int) Math.min(Integer.MAX_VALUE, activeNanos / 1_000_000L);
        state = TestState.FINISHED;
        lastReason = reason;
        sessionId++; // invalida resultados ainda em trânsito
        results.clear();
        if (mode == TestMode.SERVER) ServerBridge.sendStop();
        deathPolicy.onTestFinished(reason == EndReason.DEATH, System.nanoTime());

        if (reason == EndReason.DEATH) {
            if (durationMs > bestSessionMs) bestSessionMs = durationMs;
            if (durationMs > config.bestTimeMs) config.bestTimeMs = durationMs;
        }
        config.totalRuns++;
        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(new Date(startEpochMs));
        config.addHistory(String.format(Locale.ROOT,
                "%s | %s | dano %d pts | delay %d ms | duracao %d ms | recebidos %d | bloqueados %d | configurado %.1f pts | registrado %.1f pts | itens removidos %d | %s",
                date, mode.code, runDamagePoints, runDelayMs, durationMs, landed, blocked,
                mode == TestMode.LOCAL ? requestedPoints : 0.0, appliedPoints, itemGate.getRemovedCount(), reason.code));
        config.save();

        statusMessage = "Teste encerrado: " + reason.label + ".";
        if (mc.thePlayer != null) {
            mc.thePlayer.addChatMessage(new ChatComponentText("\u00a76[Warp Damage] \u00a7fTeste encerrado (" + reason.label
                    + "): tempo " + Fmt.duration(durationMs) + ", golpes recebidos " + landed
                    + ", dano registrado " + Fmt.hearts(appliedPoints) + " corações"
                    + (itemGate.getRemovedCount() > 0 ? ", itens removidos " + itemGate.getRemovedCount() : "") + "."));
        }
    }

    // ------------------------------------------------------------------ eventos

    /** Chamado a cada frame (RenderTickEvent, fase START). Dirige o cronômetro e o agendador. */
    public void onRenderTick() {
        long now = System.nanoTime();
        long dt = now - lastNanos;
        lastNanos = now;

        drainResults();
        // A tela de morte foi pulada: fecha o teste por morte (depois de contabilizar o último golpe, se já chegou).
        if (deathPolicy.consumeScreenSeen() && isActive()) finish(EndReason.DEATH);
        if (state != TestState.RUNNING) return;
        if (mc.theWorld == null || mc.thePlayer == null) {
            finish(EndReason.INTERRUPTED);
            return;
        }
        if (isGamePaused()) return; // jogo pausado no single-player: o tempo do teste também para
        activeNanos += dt;
        if (mode == TestMode.LOCAL && scheduler.poll(activeNanos)) {
            fireLocalHit();
        }
    }

    /** Chamado a cada tick do cliente (20/s, fase END). */
    public void onClientTick() {
        if (!isActive()) return;
        drainResults();
        if (!isActive()) return;

        EntityPlayerSP p = mc.thePlayer;
        if (mc.theWorld == null || p == null) {
            finish(EndReason.INTERRUPTED);
            return;
        }
        float cur = p.getHealth() + p.getAbsorptionAmount();
        if (mode != TestMode.LOCAL && state == TestState.RUNNING && trackedPlayer == p
                && trackedHealth >= 0F && cur < trackedHealth - 0.001F) {
            landed++;
            appliedPoints += trackedHealth - cur;
        }
        trackedPlayer = p;
        trackedHealth = cur;

        if (p.getHealth() <= 0.0F || p.isDead) {
            finish(EndReason.DEATH);
        }
    }

    /** Desconexão ou descarregamento do mundo. */
    public void onDisconnect() {
        if (isActive()) finish(EndReason.INTERRUPTED);
    }

    // ------------------------------------------------------------------ dano local

    private boolean isGamePaused() {
        IntegratedServer server = mc.getIntegratedServer();
        return mc.isSingleplayer() && mc.currentScreen != null && mc.currentScreen.doesGuiPauseGame()
                && server != null && !server.getPublic();
    }

    private void fireLocalHit() {
        final IntegratedServer server = mc.getIntegratedServer();
        if (server == null || mc.thePlayer == null) return;
        final UUID id = mc.thePlayer.getUniqueID();
        final float amount = runDamagePoints;
        final int sid = sessionId;
        server.addScheduledTask(new Runnable() {
            @Override
            public void run() {
                results.add(applyOnServer(server, id, amount, sid));
            }
        });
    }

    /** Executa na thread do servidor: aplica o dano pelo mecanismo normal do jogo e mede o efeito real. */
    private static HitResult applyOnServer(MinecraftServer server, UUID id, float amount, int sid) {
        EntityPlayerMP target = server.getConfigurationManager().getPlayerByUUID(id);
        if (target == null) {
            return new HitResult(sid, amount, 0F, false, false, false, true);
        }
        float before = target.getHealth() + target.getAbsorptionAmount();
        boolean inInvulnerability = target.hurtResistantTime > 10;
        boolean accepted = target.attackEntityFrom(WarpDamageSource.INSTANCE, amount);
        float after = target.getHealth() + target.getAbsorptionAmount();
        float applied = Math.max(0F, before - after);
        boolean dead = target.getHealth() <= 0.0F || target.isDead;
        return new HitResult(sid, amount, applied, accepted, inInvulnerability, dead, false);
    }

    private void drainResults() {
        HitResult r;
        while ((r = results.poll()) != null) {
            if (r.sessionId != sessionId || !isActive()) continue;
            if (r.targetMissing) continue;
            requestedPoints += r.requested;
            if (r.applied > 0.0001F) {
                landed++;
                appliedPoints += r.applied;
                if (r.applied < r.requested - 0.001F) reduced++;
            } else {
                blocked++;
                if (r.wasInInvulnerability) blockedByInvulnerability++;
            }
            if (r.died) {
                finish(EndReason.DEATH);
                return;
            }
        }
    }

    // ------------------------------------------------------------------ leitura (GUI/HUD)

    public TestState getState() { return state; }
    public TestMode getMode() { return (isActive() || state == TestState.FINISHED) ? mode : previewMode(); }
    public EndReason getLastReason() { return lastReason; }
    public String getStatusMessage() { return statusMessage; }
    public long getElapsedMs() { return activeNanos / 1_000_000L; }
    public int getLanded() { return landed; }
    public int getBlocked() { return blocked; }
    public int getBlockedByInvulnerability() { return blockedByInvulnerability; }
    public int getReduced() { return reduced; }
    public long getSkippedSlots() { return scheduler.getSkippedSlots(); }
    public double getAppliedPoints() { return appliedPoints; }
    public int getBestSessionMs() { return bestSessionMs; }
    public int getBestAllTimeMs() { return config.bestTimeMs; }
    /** true se a tela "Morreste!" deve ser pulada agora (teste em andamento ou acabou de terminar por morte). */
    public boolean shouldSkipDeathScreen() { return deathPolicy.shouldSkip(isActive(), System.nanoTime()); }
    public void onDeathScreenSkipped() { deathPolicy.onSkipped(); }
    public ItemRemovalGate getItemGate() { return itemGate; }
    public boolean isItemRemovalActive() { return itemGate.isActive(); }
    public int getItemsRemoved() { return itemGate.getRemovedCount(); }
    public int getRunDamagePoints() { return runDamagePoints; }
    public int getRunDelayMs() { return runDelayMs; }

    /** Dano solicitado acumulado; NaN fora do treino local (o servidor decide o que aplica). */
    public double getRequestedPoints() {
        return (mode == TestMode.LOCAL || !(isActive() || state == TestState.FINISHED)) ? requestedPoints : Double.NaN;
    }

    public float getCurrentHealth() {
        return mc.thePlayer != null ? mc.thePlayer.getHealth() : 0F;
    }

    public float getMaxHealth() {
        return mc.thePlayer != null ? mc.thePlayer.getMaxHealth() : 20F;
    }

    public String getWarning() {
        boolean frozen = isActive() || state == TestState.FINISHED;
        TestMode m = frozen ? mode : previewMode();
        int delay = frozen ? runDelayMs : TestPresets.DELAY_MS[config.delayIndex];
        if (m == TestMode.MONITOR) {
            return "Modo monitor: servidor sem autorização. Só registra o dano real; não aplica dano nem remove itens dropados.";
        }
        if (m == TestMode.SERVER) {
            return "Modo servidor: o servidor aplica o dano e o mod só mede. A remoção de itens dropados não é feita.";
        }
        if (delay < TestPresets.INVULNERABILITY_MS) {
            return "Delay < 500 ms: a invulnerabilidade temporária (0,5 s) bloqueia golpes; só o dano realmente aplicado conta.";
        }
        return "";
    }
}
