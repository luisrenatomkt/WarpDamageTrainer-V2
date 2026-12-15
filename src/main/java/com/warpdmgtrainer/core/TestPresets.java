package com.warpdmgtrainer.core;

/** Valores fixos oferecidos na interface (dano em pontos de vida e delay em milissegundos). */
public final class TestPresets {
    private TestPresets() {}

    /** 1 coração = 2 pontos de vida. Índice 0 = 1 coração ... índice 8 = 5 corações. */
    public static final int[] DAMAGE_POINTS = {2, 3, 4, 5, 6, 7, 8, 9, 10};

    /** Intervalos entre golpes, em milissegundos. */
    public static final int[] DELAY_MS = {2000, 1750, 1250, 1000, 750, 500, 250, 100, 50, 10};

    /** Janela de invulnerabilidade temporária do Minecraft 1.8.9 (10 ticks). */
    public static final int INVULNERABILITY_MS = 500;
}
