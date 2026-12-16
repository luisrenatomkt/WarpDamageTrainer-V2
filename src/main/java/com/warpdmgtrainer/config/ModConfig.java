package com.warpdmgtrainer.config;

import com.warpdmgtrainer.core.TestPresets;
import net.minecraftforge.common.config.Configuration;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Configurações e estatísticas persistidas em config/warpdmgtrainer.cfg. */
public class ModConfig {
    private static final String CAT_GERAL = "geral";
    private static final String CAT_HUD = "hud";
    private static final String CAT_STATS = "estatisticas";
    private static final int MAX_HISTORY = 25;

    private final Configuration cfg;

    public int damageIndex = 2;   // 2 corações
    public int delayIndex = 5;    // 0,50 s
    public int recraftIndex = -1; // -1 = nenhum; 0 cogumelos, 1 cacto, 2 cocoa
    public boolean hudEnabled = true;
    public int hudX = 4;
    public int hudY = 4;
    public int bestTimeMs = 0;
    public int totalRuns = 0;
    public final List<String> history = new ArrayList<String>();

    public ModConfig(File file) {
        this.cfg = new Configuration(file);
    }

    public void load() {
        cfg.load();
        damageIndex = cfg.getInt("nivelDano", CAT_GERAL, 2, 0, TestPresets.DAMAGE_POINTS.length - 1,
                "Indice do nivel de dano (0 = 1 coracao ... 8 = 5 coracoes).");
        delayIndex = cfg.getInt("indiceDelay", CAT_GERAL, 5, 0, TestPresets.DELAY_MS.length - 1,
                "Indice do delay (0 = 2,00 s ... 9 = 0,01 s).");
        recraftIndex = cfg.getInt("recraft", CAT_GERAL, -1, -1, 2,
                "Recraft entregue ao iniciar o teste (-1 = nenhum, 0 = cogumelos, 1 = cacto, 2 = cocoa beans)." );
        hudEnabled = cfg.getBoolean("hudAtivo", CAT_HUD, true, "Mostra o HUD durante o teste.");
        hudX = cfg.getInt("hudX", CAT_HUD, 4, 0, 4000, "Posicao X do HUD.");
        hudY = cfg.getInt("hudY", CAT_HUD, 4, 0, 4000, "Posicao Y do HUD.");
        bestTimeMs = cfg.getInt("melhorTempoMs", CAT_STATS, 0, 0, Integer.MAX_VALUE,
                "Melhor tempo de sobrevivencia (somente testes encerrados por morte), em ms.");
        totalRuns = cfg.getInt("totalTestes", CAT_STATS, 0, 0, Integer.MAX_VALUE, "Total de testes concluidos.");
        String[] h = cfg.getStringList("historico", CAT_STATS, new String[0],
                "Historico dos ultimos testes (mais recente primeiro).");
        history.clear();
        for (String s : h) history.add(s);
        if (cfg.hasChanged()) cfg.save();
    }

    public void save() {
        cfg.get(CAT_GERAL, "nivelDano", 2).set(damageIndex);
        cfg.get(CAT_GERAL, "indiceDelay", 5).set(delayIndex);
        cfg.get(CAT_GERAL, "recraft", -1).set(recraftIndex);
        cfg.get(CAT_HUD, "hudAtivo", true).set(hudEnabled);
        cfg.get(CAT_HUD, "hudX", 4).set(hudX);
        cfg.get(CAT_HUD, "hudY", 4).set(hudY);
        cfg.get(CAT_STATS, "melhorTempoMs", 0).set(bestTimeMs);
        cfg.get(CAT_STATS, "totalTestes", 0).set(totalRuns);
        cfg.get(CAT_STATS, "historico", new String[0]).set(history.toArray(new String[history.size()]));
        cfg.save();
    }

    public void addHistory(String entry) {
        history.add(0, entry);
        while (history.size() > MAX_HISTORY) history.remove(history.size() - 1);
    }
}
