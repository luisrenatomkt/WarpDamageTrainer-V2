package com.warpdmgtrainer.core;

/** Tipos de recraft oferecidos no painel. */
public enum RecraftType {
    MUSHROOM("Cogumelos", "COGUMELOS", "tigelas + cogumelo vermelho e marrom", 2),
    CACTUS("Cacto", "CACTO", "tigelas + cacto", 1),
    COCOA("Cocoa beans", "COCOA BEANS", "tigelas + cocoa beans", 1);

    public final String label;
    public final String buttonLabel;
    public final String detail;
    /** Quantos slots de ingredientes o kit usa (além das tigelas). */
    public final int ingredientSlots;

    RecraftType(String label, String buttonLabel, String detail, int ingredientSlots) {
        this.label = label;
        this.buttonLabel = buttonLabel;
        this.detail = detail;
        this.ingredientSlots = ingredientSlots;
    }
}
