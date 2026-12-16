package com.warpdmgtrainer.core;

/**
 * Disposição do kit no inventário, copiada dos prints de referência:
 * hotbar slot 0 = sua espada (intocado); 5º, 6º e 7º slots da fileira de cima do inventário = tigelas e ingredientes;
 * todos os demais slots = sopa. Índices do InventoryPlayer: 0-8 hotbar, 9-35 inventário.
 * Sem dependência do Minecraft.
 */
public final class KitLayout {
    public enum Role { KEEP, SOUP, BOWL, INGREDIENT_A, INGREDIENT_B }

    public static final int SLOT_COUNT = 36;
    public static final int BOWL_SLOT = 13;        // 5º slot da fileira de cima
    public static final int INGREDIENT_A_SLOT = 14; // 6º
    public static final int INGREDIENT_B_SLOT = 15; // 7º (só cogumelos)

    private KitLayout() {}

    public static Role roleFor(int slot, RecraftType type) {
        if (slot == 0) return Role.KEEP;
        if (slot == BOWL_SLOT) return Role.BOWL;
        if (slot == INGREDIENT_A_SLOT) return Role.INGREDIENT_A;
        if (slot == INGREDIENT_B_SLOT && type.ingredientSlots >= 2) return Role.INGREDIENT_B;
        return Role.SOUP;
    }
}
