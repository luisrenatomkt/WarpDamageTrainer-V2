package com.warpdmgtrainer.core;

public enum TestMode {
    LOCAL("Treino local", "LOCAL"),
    SERVER("Servidor autorizado", "SERVIDOR"),
    MONITOR("Monitor (somente leitura)", "MONITOR");

    public final String label;
    public final String code;

    TestMode(String label, String code) {
        this.label = label;
        this.code = code;
    }
}
