# Alinhar as telas do app com o artifact

Review de 2026-12-03: cada tela do app no emulador (Android, dados reais do core-api local) contra o
export do artifact, hoje em `sotaque-design-system/screens/` (abra com `python -m http.server` dentro
da pasta). Regra: o artifact manda no visual; o app só diverge onde a função pede, e aí a
divergência fica registrada aqui.

## Estado por tela

| Tela | Referência | Distância | O que falta |
|---|---|---|---|
| Home | `Main` | Feito, menos % por tópico | Cabeçalho verde com idioma, streak, "Olá, nome" e "Bora conversar?"; tópicos em cartões; barra inferior. O cartão do dia é a missão de hoje ("Converse com o tutor" enquanto ela carrega ou se o tutor falhar); o tópico mostra o nível em vez de "% concluído" |
| Progresso | `Progress` | Feito com os dados de hoje | Streak, semana em círculos, nível/cartões/acerto e a dica do Tico como na referência. "Rumo ao B1" virou "Seus cartões" (firmes) e "Onde você mais erra", até definirmos as barras por habilidade. |
| Quiz | `Quiz` | Feito | Cartão da pergunta, opções com selo A–D e faixa do resultado no rodapé. As perguntas continuam as do core-api ("O que quer dizer?", "Qual é a forma certa?"), não "Complete a frase" |
| Lição do alfabeto | `AlphabetLesson` | Feito | Cartão central, formas em fundo afundado, exemplo com a letra destacada e a figura (só onde há pixel art). Conteúdo real do core-api (28 letras do árabe, 24 caracteres do chinês) |
| Escolha de idioma | `Language` | Feito | Frase no idioma, tutor sob o avatar e a nota do fim. O seletor de nível fica (o app precisa dele; a referência não tem) |
| Conversa | `Chat` | Feito | Aberta pela missão: "Missão do dia" no cabeçalho e a tarefa no topo. A primeira fala depois da missão a conclui (como no WhatsApp) e aparece "Missão do dia concluída"; a Home passa a mostrar "Missão concluída ✓" |
| Trilha do alfabeto | `AlphabetTrack` | Feito | Visual igual, com a trilha do aluno vinda do core-api; concluir a lição cria os cartões |
| Revisão | `Review` | Feito | A dica do Tico aparece abaixo do cartão virado quando ele tem macete (o tutor escreve no 3º erro do mesmo cartão) |
| Ao vivo | `Voice` | Feito, com uma diferença de propósito | A referência é "segure para falar"; o app usa microfone aberto com detecção de turno do Realtime (mais natural numa ligação). Ao encerrar, a tela fica e mostra as correções da chamada (uma correção só, no fim, em vez de marcar cada fala ao vivo: custa uma chamada ao modelo por ligação). A legenda do tutor se traduz com um toque (a pedido, não sempre: custo) |
| Perfil | (nenhuma) | Sem referência | Aba nova: idioma e nível (trocar), nome e interesses, Lembretes, Conectar WhatsApp e Sair. Pedir uma tela no artifact |
| Lembretes | `Notifications`, `NotificationPlan` | Não comparável | A referência é a notificação na tela de bloqueio e um plano em tabela; a tela de ajustes do app não tem referência. Pedir uma no artifact antes de mexer |

## Decisões

- **Barra inferior** (Conversar, Revisar, Progresso, Perfil), como na referência. Conversar é a Home;
  Revisar abre a revisão do dia como exercício (com ✕); Progresso e Perfil ficam por cima da Home.
- **O que estava na grade "Praticar"**: Ao vivo virou o botão de ligação no cabeçalho da conversa;
  Quiz é o botão no fim da revisão; Alfabeto é o primeiro tópico nos idiomas de outra escrita;
  Lembretes e Sair estão no Perfil.
- **Barra de status**: o `App` decide a cor dos ícones pela tela do topo (verde = ícones claros), em
  vez de cada tela pedir e devolver (a troca entre telas deixava a cor errada).

## Falta (depende do core-api)

- % concluído por tópico, barras por
  habilidade no Progresso ("Rumo ao B1").

## Ordem sugerida

1. ~~Pequenos acertos: Conversa, Trilha, Escolha de idioma, Revisão.~~ Feito em 2026-12-03.
2. ~~Lição do alfabeto e Quiz.~~ Feito em 2026-12-03.
3. ~~Progresso com os dados de hoje.~~ Feito em 2026-12-03.
4. ~~Home + barra inferior + Perfil.~~ Feito em 2026-12-04.
