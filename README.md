# Warp Damage Trainer

Mod **client-side** para Minecraft Java **1.8.9** (Forge **11.15.1.2318**) que executa um teste de resistência a dano configurável (Damage Tank Test), inspirado no conceito Warp Damage.

| Item | Valor |
|---|---|
| Nome / ID interno | Warp Damage Trainer / `warpdmgtrainer` |
| Versão | 1.1.0 |
| Minecraft / Loader | 1.8.9 / Forge 1.8.9-11.15.1.2318-1.8.9 |
| Java | 8 |
| Build | Gradle 2.14.1 + ForgeGradle 2.1-SNAPSHOT, mappings `stable_22` |
| Idioma | Português do Brasil |

## Como usar no jogo

* **K** abre e fecha a interface (a tecla pode ser trocada em Controles > Warp Damage Trainer).
* **J** liga/desliga o HUD do teste.
* Escolha o dano (1 a 5 corações, de 0,5 em 0,5) e o delay (2,00 s a 0,01 s), depois clique em **INICIAR TESTE**.
* A interface **não pausa o jogo**: o teste continua com ela aberta. Se você pausar o jogo no single-player (ESC), o cronômetro e os golpes também param.

### Modos

* **Treino local (single-player)**: o dano é aplicado de verdade ao jogador, na thread do servidor integrado, pelo mecanismo normal do jogo (`attackEntityFrom`). Armadura, Resistência, absorção, encantamentos e invulnerabilidade temporária funcionam normalmente. O primeiro golpe é imediato.
* **Servidor autorizado**: só ativo se o servidor anunciar suporte (veja "Protocolo para servidores").
* **Monitor**: em qualquer servidor sem suporte, o mod **não aplica dano nenhum**; apenas registra o dano real recebido (queda de vida + absorção) e o tempo de sobrevivência. O mod nunca envia pacotes por conta própria, não tenta contornar anticheat nem aplica dano em servidor de terceiros.

Não funciona em criativo nem espectador (a interface mostra uma mensagem explicando).

### Remoção automática de itens dropados (v1.1.0)

Enquanto o teste estiver **em execução ou pausado** no **treino local** e você estiver vivo, qualquer item que você largar (tecla Q, Ctrl+Q, soltar fora do inventário, Q sobre um slot) **desaparece na hora**: o evento `ItemTossEvent` do Forge é cancelado antes de o item virar entidade, então nada fica no chão, nada acumula e o inventário não é tocado. Só itens largados por você são afetados; blocos quebrados, mobs, drops de outros jogadores e itens já no chão não são mexidos.

* **Sem botão.** O recurso liga ao iniciar o teste pelo painel e desliga sozinho quando o teste termina por qualquer motivo.
* **Morte:** o `LivingDeathEvent` fecha a remoção na própria thread do servidor, no instante da morte; em seguida o teste é encerrado, o resultado é registrado e o HUD some como antes. Depois disso os drops (inclusive os da morte) seguem o comportamento normal do Minecraft e podem ser coletados.
* **Renascer:** o mod continua desligado até você clicar em INICIAR TESTE de novo. Um novo início zera o contador "Itens removidos".
* **Multiplayer:** o servidor é quem cria e remove entidades de item, e o cliente não pode impedir isso. Por isso, nos modos Monitor e Servidor a remoção **não é ativada** e nenhum drop é alterado (a interface informa). Esconder o item só no seu cliente deixaria o item existindo no servidor, e isso não foi implementado de propósito.
* Limitação conhecida: depende de `ItemTossEvent` cobrir todos os caminhos de "largar item" do Forge 1.8.9; isso precisa ser confirmado no jogo.

### Honestidade das estatísticas

* **Dano configurado** = soma do dano pedido em cada tentativa. **Dano registrado** = vida + absorção que realmente diminuíram. São mostrados separadamente.
* Golpes que não causam dano (bloqueados pela invulnerabilidade temporária) entram em **Golpes bloqueados**, não em "Golpes recebidos".
* O Minecraft 1.8.9 dá **0,5 s (10 ticks)** de invulnerabilidade após um dano: golpes de mesmo valor dentro dessa janela são bloqueados. Por isso, delays abaixo de 500 ms (250, 100, 50, 10 ms) **não aumentam o dano real** no treino local, e a interface avisa isso.
* O **Melhor tempo** só considera testes encerrados por **morte**. O motivo (morte, encerramento manual, interrupção) fica no histórico.
* Precisão do tempo de morte: até cerca de 1 tick do servidor (~50 ms).

### Temporizador

Baseado em tempo ativo (`System.nanoTime`), consultado a cada frame. Cada consulta libera **no máximo um golpe**; se o jogo travar e vários intervalos passarem, os perdidos são **descartados** (contador "Descartados (FPS)"), nunca executados em rajada. Não há threads nem timers extras: tudo roda nos eventos de tick do Forge, e o teste é encerrado como "interrupção" ao sair do mundo ou desconectar.

### Persistência

`.minecraft/config/warpdmgtrainer.cfg` guarda nível de dano, delay, HUD, melhor tempo, total de testes e histórico dos últimos 25 testes (início, modo, dano, delay, duração, golpes, dano configurado/registrado e motivo).

## Estrutura

```
src/main/java/com/warpdmgtrainer/
  WarpDamageTrainer.java        classe principal (@Mod, registro de eventos)
  config/ModConfig.java         configurações + estatísticas persistidas
  core/HitScheduler.java        temporização sem rajadas (sem dependência do Minecraft)
  core/TestManager.java         gerenciador do teste e coletor de estatísticas
  core/WarpDamageSource.java    fonte de dano (respeita armadura/poções)
  core/Fmt.java, TestPresets    formatação pt-BR e tabelas de dano/delay
  client/GuiWarpDamage.java     interface (GuiScreen nativa)
  client/HudRenderer.java       HUD
  client/ItemRemovalEvents.java remoção de itens dropados (ItemTossEvent, LivingDeathEvent)
  core/ItemRemovalGate.java     estado da remoção (thread-safe, testável)
  client/ClientEvents.java      teclas, ticks, conexão
  net/ServerBridge.java + mensagens   integração opcional com servidores
tools/SelfCheck.java            verificações da lógica pura
```

## Compilar pelo GitHub Actions

1. Crie um repositório no GitHub (ex.: `WarpDamageTrainer`), sem README inicial.
2. Envie o conteúdo desta pasta (a raiz do repositório deve conter `build.gradle` e `.github/`):
   ```
   git init
   git add .
   git commit -m "Warp Damage Trainer 1.1.0"
   git branch -M main
   git remote add origin https://SEU_USUARIO/WarpDamageTrainer.git   # use a URL do seu repositório
   git push -u origin main
   ```
   Pelo site também funciona (Add file > Upload files), mas confirme que a pasta oculta `.github/workflows/build.yml` foi enviada.
3. Abra a aba **Actions**. O workflow roda a cada push em `main`/`master` e também manualmente (**Run workflow**).
4. Quando terminar, abra a execução e baixe o artefato **WarpDamageTrainer-jar** (rodapé da página, seção *Artifacts*).

**Caminho do .jar:** dentro do runner, `build/libs/WarpDamageTrainer-1.1.0.jar`; para você, o arquivo vem dentro do artefato `WarpDamageTrainer-jar` (um .zip contendo o .jar).

Detalhes da compilação:

* Usa **Java 8** (Temurin) e **Gradle 2.14.1**, baixado pelo script `gradlew` (um Gradle moderno não funciona com ForgeGradle 2.1). O script é um *bootstrap* próprio, sem `gradle-wrapper.jar`; rode com `sh ./gradlew ...` (no Windows, `gradlew.bat`).
* O workflow roda `setupCIWorkspace build`, falha com erro se não houver `.jar` e publica o artefato.
* A primeira execução baixa o Minecraft/Forge/MCP e pode levar vários minutos; o cache acelera as seguintes.
* Se o passo "Compilar" falhar ao resolver `ForgeGradle:2.1-SNAPSHOT` ou baixar arquivos do Forge, o problema é de infraestrutura de repositórios antigos (ForgeGradle 2.x depende de URLs legadas). Envie o log do passo para diagnóstico.

## Instalar no Minecraft

1. Instale o Minecraft Forge **1.8.9 - 11.15.1.2318** (instalador oficial do Forge para 1.8.9) com Java 8.
2. Copie `WarpDamageTrainer-1.1.0.jar` para `.minecraft/mods`.
3. Abra o perfil **Forge** e entre em um mundo de sobrevivência ou aventura.

## Protocolo para servidores (Modo B)

Canal `warpdmgtrainer` (SimpleNetworkWrapper). O cliente só responde depois de ser anunciado:

* `0` Servidor → Cliente `ServerHello`: `int protocolo` (1), `boolean testesPermitidos`.
* `1` Cliente → Servidor `TestRequest`: `byte acao` (1 = iniciar, 0 = parar), `float danoEmPontos`, `int intervaloMs`.

O servidor decide se atende e é ele quem aplica o dano. Este repositório **não** inclui o lado do servidor; sem ele o mod fica em modo monitor.

## Testes e validação

Executado de verdade (ambiente do desenvolvimento, sem Minecraft):

* `tools/SelfCheck.java` compila e roda a lógica pura (`HitScheduler`, `Fmt`, `TestPresets`, `ItemRemovalGate`): **todas as verificações passaram**, incluindo as da v1.0.0 (tabelas, formatação, temporizador sem rajadas).
* Cenários A a F da remoção de itens, **simulados sobre `ItemRemovalGate`** (eventos de drop e morte simulados; **não é teste dentro do jogo**): A) espada some com o teste ativo; B) vários itens somem; C) morte do dono desativa na hora; D) depois da morte a espada permanece; E) após renascer segue desligado; F) novo início reativa e zera o contador. Também: item de outro jogador não é removido, fim manual/interrupção desativa, jogador sem vida nunca tem item removido.
* `mcmod.info` (JSON), `build.yml` (YAML) e `gradlew` (sintaxe sh) validados; nenhum erro de sintaxe Java no projeto (os únicos erros restantes são símbolos do Minecraft/Forge ausentes neste ambiente).

**Não executado** (sem acesso a Minecraft/Forge/Gradle aqui; os repositórios do Forge estavam inacessíveis): compilação com ForgeGradle, geração do `.jar`, e todo teste dentro do jogo (interface, HUD, dano real, persistência, remoção real de itens, morte e renascimento). Os nomes da API Forge 1.8.9 foram conferidos por revisão, não por compilação. A primeira execução do workflow é o teste real; se der erro, envie o log.

Para rodar as verificações da lógica pura (JDK 8+):

```
javac -d /tmp/sc src/main/java/com/warpdmgtrainer/core/{Fmt,HitScheduler,TestPresets,ItemRemovalGate}.java tools/SelfCheck.java
java -cp /tmp/sc SelfCheck
```
