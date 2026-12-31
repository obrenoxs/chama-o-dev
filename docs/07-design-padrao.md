# Chama o Dev: Design Padrão

> Documento 07. Regras visuais que valem para todas as telas do protótipo (Penpot) e do front-end. Complementa o documento 06 (logo, paleta base).

## 1. Direção

Clara, leve e acolhedora. Fundo creme, formas suaves (círculos e cantos arredondados), cartões que flutuam e o azul-marinho como contraste. O tom é de convite: quem chega deve entender em segundos o que fazer.

## 2. Home aprovada

Página creme com um grande círculo azul-marinho no canto superior direito e um círculo amarelo pequeno no canto inferior esquerdo. Elementos, de cima para baixo:

1. Topo: logo e nome "Chama o Dev" à esquerda; "Catálogo" e "Como funciona" à direita.
2. Título "Tem um chamado aberto. Chama o Dev." com a segunda frase em laranja escuro.
3. Texto de apoio. Os números do projeto (chamados, níveis, Java), que aparecem na imagem 01, foram retirados.
4. Cartão de entrada à direita: "Comece seu primeiro chamado", botão "Entrar com GitHub" e o link "ver o catálogo sem entrar".

## 3. Cores

| Papel | Nome | Hex |
| --- | --- | --- |
| Fundo da página | Creme | `#F6EFE3` |
| Cartões | Papel | `#FFFAF2` |
| Borda de cartão | Bege | `#D9CFBD` |
| Texto e contraste | Azul-marinho | `#1B1A2E` |
| Ação principal e chama | Laranja | `#FF7A1A` |
| Texto de destaque sobre creme | Laranja escuro | `#D9580A` |
| Forma de apoio | Amarelo claro | `#FFE6A3` |

O laranja `#FF7A1A` não deve ser usado como cor de texto sobre creme (contraste baixo); use o laranja escuro. Texto sobre laranja é sempre azul-marinho.

### Cores de apoio

Lidas das imagens de `docs/telas/`.

| Papel | Hex |
| --- | --- |
| Texto de apoio | `#5C5963` |
| Fundo de tags e do filtro em segmentos | `#EFE6D5` |
| Cartão apagado (etapa que não é a atual) | `#FCF7EE` |
| Linha tracejada do ticket | `#CDBFA6` |
| Borda do botão secundário e etapa pendente | `#B9AD97` |
| Etapa concluída e borda do cartão entregue | `#2FA36B` |
| Marcador de etapa já passada | `#60B689` |
| Ação destrutiva (excluir conta), com texto branco `#FFFFFF` | `#B42318` |
| Aviso (GitHub indisponível): fundo e borda, com o texto do nível médio | `#FFF4D6` e `#E0B84A` |
| Erro de campo: texto e borda | `#A32D2D` e `#E24B4A` |

O laranja escuro `#D9580A` sobre creme só passa no contraste para texto grande: use-o em títulos, nunca em texto corrido.

### Níveis e estados

| Item | Fundo | Texto |
| --- | --- | --- |
| Fácil | `#C8ECD9` | `#14532D` |
| Médio | `#FFE6A3` | `#5C3D00` |
| Difícil | `#F7C1C1` | `#7F1D1D` |
| CI passando | `#C8ECD9` | `#14532D` |
| CI falhando | `#F7C1C1` | `#7F1D1D` |
| CI indisponível | `#E4DDCF` | `#4A4535` |

O tipo do chamado (BUG ou FEATURE) usa texto em fonte mono, sem cor de fundo, para não competir com o nível.

## 4. Tipografia

| Uso | Fonte | Peso e tamanho |
| --- | --- | --- |
| Título principal | Plus Jakarta Sans | 800, 32 px |
| Título de seção | Plus Jakarta Sans | 800, 18 a 24 px |
| Texto | Plus Jakarta Sans | 400 ou 500, 14 px |
| Apoio | Plus Jakarta Sans | 400, 12 px |
| Tags, tipo do chamado, números do CI | JetBrains Mono | 400 ou 500, 11 px |

Substitui a definição de Inter do documento 06.

## 5. Componentes

| Componente | Regra |
| --- | --- |
| Cartão | Fundo papel, borda bege de 0,5 px, canto de 20 px, padding de 18 a 20 px |
| Botão | Canto de 12 px, texto em peso 700; primário azul-marinho com texto creme, destaque laranja com texto azul-marinho |
| Chip de nível | Pílula, 11 px, peso 700, cores da tabela de níveis |
| Campo de texto | Fundo papel, borda bege, canto de 12 px |
| Ticket (card de chamado) | Cartão com chip de nível, tipo em mono, título em peso 800 e empresa em texto de apoio; linha tracejada separa o rodapé |

Regra de ênfase: no máximo um botão laranja por tela.

## 6. Espaçamento e forma

Base de 4 px (múltiplos de 8 na maior parte). Cantos: 20 px em cartões, 12 px em botões e campos, pílula em chips. Sem sombras; o destaque vem da cor e da borda.

### Telas grandes

Os tamanhos deste documento são os do quadro do protótipo, com 680 px de largura. A partir de **1024 px** de janela, texto e componentes são ampliados em **25%** (texto de 17,5 px, tags de 13,75 px). Abaixo disso, valem os tamanhos deste documento. No código, é a fonte base (`html`) que muda, por isso todo tamanho é escrito em `rem`.

A página **ocupa a largura da janela**, com o logo à esquerda, o menu à direita e margens pequenas, como no protótipo, até **1400 px**; acima disso fica centralizada. Os círculos de fundo seguem as proporções do quadro (o azul-marinho a partir de 1280 px, onde o menu cabe inteiro sobre ele, com texto creme; o amarelo a partir de 768 px).

Com o usuário logado, o cabeçalho mostra o menu e o avatar, que leva à conta. O botão **Sair** fica na página da conta (tela 15).

## 7. Tom do texto

Sentenças curtas, verbo primeiro nos botões, sem pontuação final em rótulos. Exemplos: "Entrar com GitHub", "Ver o catálogo", "Iniciar chamado", "Entregar solução". Mensagens de erro dizem o que houve e o que fazer.

## 8. Telas aprovadas

| Tela | Decisão |
| --- | --- |
| Home | Círculo azul-marinho no canto, título e cartão de entrada (seção 2) |
| Catálogo | Grade de cards em formato de ticket (3 por linha), filtro de nível em segmentos, filtro de tipo opcional, paginação de 10 em 10. Sem filtro por tag no MVP (a API filtra só por nível e tipo) |
| Detalhe do chamado | Disponível: duas colunas, com cartão de ações à direita. Em andamento e concluído: jornada em 3 etapas (Iniciado, Resolver, Entregar) |
| Meus chamados | Em andamento em cards com botão Continuar; concluídos em lista compacta com selo de CI e data |
| Perfil público | Cartão de topo (avatar, nome, usuário, Ver no GitHub, números), nuvem de conceitos praticados e lista de chamados concluídos com selo de CI e link da solução. "Membro desde", que aparece na imagem 07, ficou fora do MVP |
| Minha conta | Dados do usuário com o botão Sair e, em um cartão com borda vermelha, a exclusão, confirmada em um diálogo com o nome de usuário |

O nome da empresa fictícia, presente em várias imagens, também ficou fora do MVP (documento 08, seção 6.2).

### Estados do detalhe

| Estado | Ação principal | Ações secundárias |
| --- | --- | --- |
| Disponível | Iniciar chamado | Ver repositório modelo |
| Em andamento | Entregar solução (campo do link) | Abrir repositório modelo |
| Concluído | Nenhuma | Editar link, Atualizar selo (no máximo uma vez por minuto, RN-41) |

Mensagens de erro do detalhe: link inválido, repositório privado ou inexistente, repositório que não veio do template, GitHub indisponível e "espere um minuto para atualizar de novo" (429).

## Histórico

| Data | Mudança |
| --- | --- |
| 2026-12-10 | Home aprovada (círculo azul-marinho, cartão de entrada); paleta, tipografia e componentes definidos |
| 2026-12-10 | Catálogo (grade de tickets) e detalhe do chamado (três estados) aprovados |
| 2026-12-10 | Meus chamados e perfil público aprovados |
| 2026-12-30 | Cores de apoio registradas a partir das telas (item 13.03) |
| 2026-12-30 | Ampliação de 25% em telas a partir de 1024 px |
| 2026-12-30 | Página na largura da janela, círculos de fundo e avatar no cabeçalho |
| 2026-12-30 | Home sem os números do projeto; páginas curtas (home, como funciona, avisos) centralizadas na altura |
