package com.warpdmgtrainer.core;

/**
 * Agendador de golpes baseado em "tempo ativo" (nanossegundos acumulados apenas enquanto o teste roda).
 *
 * Regras:
 *  - no máximo UM golpe por chamada de poll(), mesmo que o jogo tenha travado e vários intervalos tenham passado;
 *  - os intervalos perdidos são descartados (contados em skippedSlots), nunca executados em rajada;
 *  - sem deriva: quando o jogo está em dia, o próximo golpe é sempre múltiplo exato do intervalo.
 * Esta classe não depende de nenhuma classe do Minecraft (pode ser testada isoladamente).
 */
public final class HitScheduler {
    private long intervalNanos = 500_000_000L;
    private long nextHitActiveNanos = 0L;
    private long skippedSlots = 0L;

    public void configure(int intervalMs) {
        if (intervalMs < 1) throw new IllegalArgumentException("intervalMs deve ser >= 1");
        this.intervalNanos = intervalMs * 1_000_000L;
    }

    /** Reinicia o agendamento: o primeiro golpe é devido imediatamente (tempo ativo = 0). */
    public void restart() {
        nextHitActiveNanos = 0L;
        skippedSlots = 0L;
    }

    /** @return true se exatamente um golpe deve ser aplicado agora. */
    public boolean poll(long activeNanos) {
        if (activeNanos < nextHitActiveNanos) return false;
        long behind = activeNanos - nextHitActiveNanos;
        long missed = behind / intervalNanos;
        nextHitActiveNanos += (missed + 1L) * intervalNanos;
        skippedSlots += missed;
        return true;
    }

    public long getSkippedSlots() { return skippedSlots; }
}
