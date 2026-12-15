package com.warpdmgtrainer.core;

import net.minecraft.util.DamageSource;

/**
 * Fonte de dano própria. NÃO ignora armadura nem poções: armadura, Resistência, absorção e
 * encantamentos de proteção reduzem o dano normalmente, como em qualquer dano comum.
 */
public class WarpDamageSource extends DamageSource {
    public static final WarpDamageSource INSTANCE = new WarpDamageSource();

    private WarpDamageSource() {
        super("warpdamage");
    }
}
