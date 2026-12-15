import com.warpdmgtrainer.core.Fmt;
import com.warpdmgtrainer.core.HitScheduler;
import com.warpdmgtrainer.core.TestPresets;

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

        System.out.println(failures == 0 ? "TODAS AS VERIFICACOES PASSARAM" : failures + " FALHA(S)");
        System.exit(failures == 0 ? 0 : 1);
    }
}
