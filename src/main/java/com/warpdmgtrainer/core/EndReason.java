package com.warpdmgtrainer.core;

public enum EndReason {
    DEATH("Morte", "MORTE"),
    MANUAL("Encerramento manual", "MANUAL"),
    INTERRUPTED("Interrupção", "INTERROMPIDO");

    public final String label;
    public final String code;

    EndReason(String label, String code) {
        this.label = label;
        this.code = code;
    }
}
