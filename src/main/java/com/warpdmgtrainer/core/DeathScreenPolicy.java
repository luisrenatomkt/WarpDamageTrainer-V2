package com.warpdmgtrainer.core;

/**
 * Decide quando a tela "Morreste!" deve ser pulada (renascimento automático).
 * Vale somente durante um teste do Warp Damage (ou nos 3 s seguintes ao fim do teste por morte,
 * caso a tela abra um instante depois de o mod detectar a morte). Fora disso a morte é normal.
 * Sem dependência do Minecraft; o relógio é passado como parâmetro para facilitar testes.
 */
public final class DeathScreenPolicy {
    private static final long WINDOW_NANOS = 3_000_000_000L;

    private long windowUntil = 0L;
    private boolean handled = false;
    private boolean screenSeen = false;

    public void onTestStarted() {
        windowUntil = 0L;
        handled = false;
        screenSeen = false;
    }

    public void onTestFinished(boolean byDeath, long nowNanos) {
        if (byDeath && !handled) windowUntil = nowNanos + WINDOW_NANOS;
    }

    public boolean shouldSkip(boolean testActive, long nowNanos) {
        return testActive || (windowUntil - nowNanos) > 0L;
    }

    /** A tela foi pulada: consome a janela (não sobra efeito para a próxima morte). */
    public void onSkipped() {
        handled = true;
        windowUntil = 0L;
        screenSeen = true;
    }

    /** true uma única vez depois de a tela ser pulada (para fechar o teste por morte no próximo frame). */
    public boolean consumeScreenSeen() {
        boolean v = screenSeen;
        screenSeen = false;
        return v;
    }
}
