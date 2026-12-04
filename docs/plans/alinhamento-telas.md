# Alinhar as telas do app com o artifact

Review de 2026-12-03: cada tela do app no emulador (Android, dados reais do core-api local) contra o
export do artifact, hoje em `sotaque-design-system/screens/` (abra com `python -m http.server` dentro
da pasta). Regra: o artifact manda no visual; o app só diverge onde a função pede, e aí a
divergência fica registrada aqui.

## Estado por tela

| Tela | Referência | Distância | O que falta |
|---|---|---|---|
| Home | `Main` | **Grande** | Ver abaixo |
| Progresso | `Progress` | Feito com os dados de hoje | Streak, semana em círculos, nível/cartões/acerto e a dica do Tico como na referência. "Rumo ao B1" virou "Seus cartões" (firmes) e "Onde você mais erra", até definirmos as barras por habilidade. Falta a barra inferior (passo 4) |
| Quiz | `Quiz` | Feito | Cartão da pergunta, opções com selo A–D e faixa do resultado no rodapé. As perguntas continuam as do core-api ("O que quer dizer?", "Qual é a forma certa?"), não "Complete a frase" |
| Lição do alfabeto | `AlphabetLesson` | Feito | Cartão central, formas em fundo afundado, exemplo com a letra destacada e a figura (só onde há pixel art). Conteúdo ainda de amostra |
| Escolha de idioma | `Language` | Feito | Frase no idioma, tutor sob o avatar e a nota do fim. O seletor de nível fica (o app precisa dele; a referência não tem) |
| Conversa | `Chat` | Feito, menos a missão | Falta "Missão do dia" no cabeçalho e a linha "Missão concluída": o app ainda não tem missão |
| Trilha do alfabeto | `AlphabetTrack` | Feito | Visual igual; o conteúdo ainda é amostra (`Samples.kt`) |
| Revisão | `Review` | Feito, menos o mnemônico | Falta a dica do Tico abaixo do cartão: o core-api não guarda mnemônico |
| Ao vivo | `Voice` | Pequena, de propósito | A referência é "segure para falar"; o app usa microfone aberto com detecção de turno do Realtime (mais natural numa ligação). Falta a correção marcada na fala do aluno e a tradução da legenda |
| Lembretes | `Notifications`, `NotificationPlan` | Não comparável | A referência é a notificação na tela de bloqueio e um plano em tabela; a tela de ajustes do app não tem referência. Pedir uma no artifact antes de mexer |

### Home (`Main`)

A referência é outra estrutura, não um ajuste:
- Cabeçalho verde-escuro com a pílula do idioma (bandeira + nome) e a do streak (🔥 12) no topo,
  "Olá, Davi" + "Bora conversar?" e o cartão "Missão de hoje" com o botão "Começar".
- "Seus tópicos" com contagem ("6 de 24") e grade 2×2 de cartões com ícone, nome e "74% concluído".
- **Barra de navegação inferior**: Conversar, Revisar, Progresso, Perfil. Não existe no app.
- O app tem no lugar a grade "Praticar" (Conversar, Ao vivo, Revisão, Quiz, Alfabeto, Progresso,
  Lembretes), que não está na referência, e o botão "Sair" no cabeçalho (na referência, isso iria
  para Perfil).

Decisão a tomar antes de codar: onde ficam Ao vivo, Quiz, Alfabeto e Lembretes quando a grade sair
(sugestão: Ao vivo e Quiz como atalhos dentro de Conversar e Revisar; Alfabeto como primeiro tópico
nos idiomas de outra escrita; Lembretes e Sair no Perfil).

Dados que faltam no core-api: nome do aluno (o cadastro não pede), missão do dia no app, percentual
por tópico.

### Progresso (`Progress`)

- Referência: pílula do streak no topo; a semana como 7 círculos (✓ nos dias com prática, "Hoje"
  pontilhado); três números (nível atual, palavras, acerto); cartão "Rumo ao B1" com barras por
  habilidade (Conversa, Gramática, Vocabulário, Pronúncia); dica do Tico; barra inferior.
- App: três cartões coloridos (sequência, cartões, acerto), gráfico de barras da semana, "Cartões
  firmes" e "Onde você mais erra".
- Dá para chegar perto com o que o core-api já tem (dias ativos, cartões, acerto, erros por
  categoria). "Rumo ao B1" pede uma definição do que é cada barra; até lá, as categorias de erro
  ocupam esse cartão.

### Quiz (`Quiz`)

- Referência: "Complete a frase", frase com lacuna num cartão branco com a tradução embaixo; opções
  com letra (A, B, C, D) em selo; feedback numa faixa no rodapé ("Quase! A certa é ...", explicação,
  "Continuar").
- App: título grande com a pergunta, opções sem letra, feedback em outro lugar. O formato de lacuna
  pede perguntas geradas de frases com a expressão (hoje são "O que quer dizer?" e "Qual é a forma
  certa?"): dá para manter as perguntas e adotar o visual (cartão, selos, faixa do rodapé).

### Lição do alfabeto (`AlphabetLesson`)

- Referência: cartão branco grande e centrado com a letra enorme, o nome, a descrição do som e
  "Ouvir" dentro do cartão; depois as 4 formas; depois o exemplo com a figura em pixel art.
- App: letra à esquerda do texto, "Ouvir" fora de cartão. Mesmo conteúdo, outro arranjo.
- O botão "Praticar o traçado" é do app (função nova, sem referência).

## Ordem sugerida

1. ~~Pequenos acertos: Conversa, Trilha, Escolha de idioma, Revisão.~~ Feito em 2026-12-03.
2. ~~Lição do alfabeto e Quiz.~~ Feito em 2026-12-03.
3. ~~Progresso com os dados de hoje.~~ Feito em 2026-12-03.
4. Home + barra inferior + Perfil, depois da decisão acima.
