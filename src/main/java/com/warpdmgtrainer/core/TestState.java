package com.warpdmgtrainer.core;

public enum TestState {
    IDLE("PARADO"),
    RUNNING("EM EXECUÇÃO"),
    PAUSED("PAUSADO"),
    FINISHED("FINALIZADO");

    public final String label;

    TestState(String label) { this.label = label; }
}
