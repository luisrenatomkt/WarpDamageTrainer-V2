package com.warpdmgtrainer.core;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Estado da remoção automática de itens dropados. Sem dependência do Minecraft.
 *
 * É consultado na thread do SERVIDOR (eventos de drop e de morte) e alterado na thread do cliente
 * (início/fim do teste), por isso usa campos volatile. A morte do jogador desativa o portão
 * diretamente, na hora, sem esperar o cliente notar.
 */
public final class ItemRemovalGate {
    private volatile boolean active = false;
    private volatile UUID owner = null;
    private final AtomicInteger removed = new AtomicInteger();

    /** Liga a remoção para um jogador e zera o contador. */
    public void activate(UUID player) {
        removed.set(0);
        owner = player;
        active = true;
    }

    /** Desliga imediatamente. Seguro chamar várias vezes. */
    public void deactivate() {
        active = false;
        owner = null;
    }

    public void resetCount() { removed.set(0); }

    public boolean isActive() { return active; }

    public int getRemovedCount() { return removed.get(); }

    /**
     * Decide se um item largado por um jogador deve sumir. Chamar apenas no servidor.
     * Só remove se o portão estiver ativo, o jogador for o dono do teste e estiver vivo.
     */
    public boolean shouldRemoveToss(UUID tosser, boolean tosserAlive) {
        if (!active) return false;
        UUID o = owner;
        if (o == null || tosser == null || !o.equals(tosser)) return false;
        if (!tosserAlive) return false;
        removed.incrementAndGet();
        return true;
    }

    /** Morte de um jogador (servidor). Se for o dono do teste, desativa na hora. */
    public void onPlayerDeath(UUID dead) {
        UUID o = owner;
        if (o != null && o.equals(dead)) deactivate();
    }
}
