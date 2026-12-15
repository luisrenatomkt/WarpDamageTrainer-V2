package com.warpdmgtrainer.core;

/** Resultado de uma tentativa de dano, medido na thread do servidor integrado. */
public final class HitResult {
    public final int sessionId;
    public final float requested;
    public final float applied;
    public final boolean accepted;
    public final boolean wasInInvulnerability;
    public final boolean died;
    public final boolean targetMissing;

    public HitResult(int sessionId, float requested, float applied, boolean accepted,
                     boolean wasInInvulnerability, boolean died, boolean targetMissing) {
        this.sessionId = sessionId;
        this.requested = requested;
        this.applied = applied;
        this.accepted = accepted;
        this.wasInInvulnerability = wasInInvulnerability;
        this.died = died;
        this.targetMissing = targetMissing;
    }
}
