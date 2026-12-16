import com.warpdmgtrainer.core.DeathScreenPolicy;
import com.warpdmgtrainer.core.Fmt;
import com.warpdmgtrainer.core.HitScheduler;
import com.warpdmgtrainer.core.ItemRemovalGate;
import com.warpdmgtrainer.core.KitLayout;
import com.warpdmgtrainer.core.RecraftType;
import com.warpdmgtrainer.core.TestPresets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Verificações da lógica pura (sem Minecraft). Uso: veja README, seção "Testes". */
public class SelfCheck {
    static int failures = 0;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "[OK]   " : "[FALHA] ") + name);
        if (!ok) failures++;
    }

    public static void main(String[] args) {
        // 1. Tabelas do enunciado
        int[] d = {2, 3, 4, 5, 6, 7, 8, 9, 10};
        int[] m = {2000, 1750, 1250, 1000, 750, 500, 250, 100, 50, 10};
        check("tabela de dano (1 a 5 coracoes = 2..10 pontos)", java.util.Arrays.equals(d, TestPresets.DAMAGE_POINTS));
        check("tabela de delay em ms", java.util.Arrays.equals(m, TestPresets.DELAY_MS));

        // 2. Formatação pt-BR
        check("hearts(2)=1", Fmt.hearts(2).equals("1"));
        check("hearts(3)=1,5", Fmt.hearts(3).equals("1,5"));
        check("hearts(10)=5", Fmt.hearts(10).equals("5"));
        check("seconds(1750)=1,75", Fmt.seconds(1750).equals("1,75"));
        check("seconds(10)=0,01", Fmt.seconds(10).equals("0,01"));
        check("duration(83456)=01:23.45", Fmt.duration(83456).equals("01:23.45"));

        // 3. Agendador a ~60 FPS, intervalo 500 ms, 10 s de tempo ativo
        HitScheduler s = new HitScheduler();
        s.configure(500);
        s.restart();
        long frame = 16_666_667L;
        int hits = 0;
        for (long t = 0; t <= 10_000_000_000L; t += frame) if (s.poll(t)) hits++;
        check("500 ms @60FPS em 10 s: 20 ou 21 golpes (obtido " + hits + ")", hits == 20 || hits == 21);

        // 4. Queda de FPS: 5 s de travamento NAO gera rajada
        s.restart();
        boolean first = s.poll(0L);
        boolean afterFreeze = s.poll(5_000_000_000L);
        boolean sameFrame = s.poll(5_000_000_000L);
        check("primeiro golpe imediato", first);
        check("apos travamento de 5 s: exatamente 1 golpe", afterFreeze && !sameFrame);
        check("intervalos perdidos descartados (9), obtido " + s.getSkippedSlots(), s.getSkippedSlots() == 9L);
        check("sem deriva: proximo golpe em 5,5 s", !s.poll(5_400_000_000L) && s.poll(5_500_000_000L));

        // 5. 10 ms com frames de 16,7 ms: nunca mais de 1 golpe por chamada, perdas contadas
        s.configure(10);
        s.restart();
        int h10 = 0;
        int maxPerPoll = 0;
        for (long t = 0; t < 1_000_000_000L; t += frame) {
            int c = 0;
            while (s.poll(t)) { c++; if (c > 1) break; }
            maxPerPoll = Math.max(maxPerPoll, c);
            h10 += Math.min(c, 1);
        }
        check("10 ms @60FPS: no maximo 1 golpe por frame (max " + maxPerPoll + ")", maxPerPoll == 1);
        check("10 ms @60FPS: ~60 golpes em 1 s (obtido " + h10 + ")", h10 >= 59 && h10 <= 61);
        check("10 ms @60FPS: slots perdidos contabilizados (" + s.getSkippedSlots() + ")", s.getSkippedSlots() > 0);

        itemRemovalScenarios();
        kitLayoutChecks();
        deathScreenChecks();

        System.out.println(failures == 0 ? "TODAS AS VERIFICACOES PASSARAM" : failures + " FALHA(S)");
        System.exit(failures == 0 ? 0 : 1);
    }

    /** Simula os eventos do servidor sobre a logica de ItemRemovalGate (NAO e teste dentro do jogo). */
    static void toss(ItemRemovalGate g, List<String> ground, UUID p, boolean alive, String item) {
        if (!g.shouldRemoveToss(p, alive)) ground.add(item); // se nao removido, o item fica no chao
    }

    static void itemRemovalScenarios() {
        ItemRemovalGate g = new ItemRemovalGate();
        List<String> ground = new ArrayList<String>();
        UUID me = UUID.randomUUID(), other = UUID.randomUUID();

        toss(g, ground, me, true, "espada");
        check("sem teste ativo: drop normal (controle)", ground.size() == 1);
        ground.clear();

        g.activate(me);
        toss(g, ground, me, true, "espada");
        check("A: teste ativo, espada dropada some", ground.isEmpty());

        for (String it : new String[]{"armadura", "picareta", "bloco", "maca", "pocao"}) toss(g, ground, me, true, it);
        check("B: varios itens dropados, todos somem (removidos=" + g.getRemovedCount() + ")",
                ground.isEmpty() && g.getRemovedCount() == 6);

        toss(g, ground, other, true, "item de outro jogador");
        check("item de OUTRO jogador nao e removido", ground.size() == 1);
        ground.clear();

        g.onPlayerDeath(other);
        check("morte de outro jogador nao desativa", g.isActive());

        g.onPlayerDeath(me);
        check("C: morte do dono desativa imediatamente", !g.isActive());

        toss(g, ground, me, false, "espada");
        check("D: apos a morte, espada permanece no chao", ground.size() == 1);
        ground.clear();

        toss(g, ground, me, true, "espada");
        check("E: apos renascer, continua desligado ate novo inicio", ground.size() == 1 && !g.isActive());
        ground.clear();

        g.activate(me);
        check("F: novo inicio zera o contador", g.getRemovedCount() == 0);
        toss(g, ground, me, true, "espada");
        check("F: remocao volta a funcionar", ground.isEmpty() && g.getRemovedCount() == 1);

        g.deactivate();
        toss(g, ground, me, true, "espada");
        check("encerramento manual/interrupcao (deactivate) devolve drops ao normal", ground.size() == 1);
        ground.clear();

        g.activate(me);
        toss(g, ground, me, false, "drop com vida zero");
        check("jogador sem vida: nada e removido mesmo com portao ativo (corrida morte/evento)", ground.size() == 1);
    }

    static void kitLayoutChecks() {
        check("3 tipos de recraft", RecraftType.values().length == 3);
        for (RecraftType t : RecraftType.values()) {
            int keep = 0, soup = 0, bowl = 0, a = 0, b = 0;
            for (int slot = 0; slot < KitLayout.SLOT_COUNT; slot++) {
                switch (KitLayout.roleFor(slot, t)) {
                    case KEEP: keep++; break;
                    case SOUP: soup++; break;
                    case BOWL: bowl++; break;
                    case INGREDIENT_A: a++; break;
                    case INGREDIENT_B: b++; break;
                }
            }
            int ing = t.ingredientSlots;
            check("kit " + t.label + ": slot 0 intacto, 1 tigela, " + ing + " ingrediente(s), resto sopa (" + soup + ")",
                    keep == 1 && bowl == 1 && a == 1 && b == (ing >= 2 ? 1 : 0) && soup == 36 - 1 - 1 - 1 - b);
            check("kit " + t.label + ": slot 0 (espada) preservado", KitLayout.roleFor(0, t) == KitLayout.Role.KEEP);
        }
        check("cogumelos usam os slots 13, 14 e 15", KitLayout.roleFor(13, RecraftType.MUSHROOM) == KitLayout.Role.BOWL
                && KitLayout.roleFor(14, RecraftType.MUSHROOM) == KitLayout.Role.INGREDIENT_A
                && KitLayout.roleFor(15, RecraftType.MUSHROOM) == KitLayout.Role.INGREDIENT_B);
        check("cacto/cocoa: slot 15 vira sopa", KitLayout.roleFor(15, RecraftType.CACTUS) == KitLayout.Role.SOUP
                && KitLayout.roleFor(15, RecraftType.COCOA) == KitLayout.Role.SOUP);
    }

    static void deathScreenChecks() {
        long sec = 1_000_000_000L;
        DeathScreenPolicy d = new DeathScreenPolicy();
        check("tela de morte: fora do teste, NAO pula (morte normal)", !d.shouldSkip(false, 0L));
        d.onTestStarted();
        check("tela de morte: teste ativo, pula", d.shouldSkip(true, 10 * sec));
        d.onSkipped();
        check("pulou: o proximo frame fecha o teste por morte (uma unica vez)", d.consumeScreenSeen() && !d.consumeScreenSeen());
        d.onTestFinished(true, 11 * sec);
        check("depois de pulada, nao sobra janela para a proxima morte", !d.shouldSkip(false, 11 * sec + 1));

        d.onTestStarted();
        d.onTestFinished(true, 20 * sec); // mod detectou a morte antes de a tela abrir
        check("morte detectada antes da tela: pula dentro de 3 s", d.shouldSkip(false, 21 * sec));
        check("janela expira apos 3 s", !d.shouldSkip(false, 24 * sec));

        d.onTestStarted();
        d.onTestFinished(false, 30 * sec); // encerramento manual
        check("encerramento manual nao abre janela: morte seguinte e normal", !d.shouldSkip(false, 30 * sec + 1));
    }
}
