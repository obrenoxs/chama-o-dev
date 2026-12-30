---
name: conferir-tela
description: Compara uma tela do front-end com a imagem aprovada em docs/telas/ (captura com Playwright, comparação visual, correção e nova captura). Uso - /conferir-tela <nome ou número da tela> [desktop|mobile]
argument-hint: "<tela> [desktop|mobile]"
---

# /conferir-tela $ARGUMENTS

Confere se a tela implementada está **fiel ao protótipo aprovado**. As imagens de referência são `docs/telas/NN-nome.png`; as regras visuais são do `docs/07-design-padrao.md`.

## 1. Preparar
- Descubra a imagem de referência em `docs/telas/` pelo número ou pelo nome (por exemplo `03-detalhe-disponivel.png`) e a rota correspondente (`docs/08`, seções 4 e 6). Se o argumento for ambíguo, liste as opções e pare.
- Largura: `desktop` (1440 px, padrão) ou `mobile` (390 px). As imagens do protótipo são de desktop; no celular, confira **hierarquia, cores e componentes**, não o enquadramento.
- Use o modo `dev:mock` (API simulada) para ter os dados e o **estado** certo da tela (por exemplo, "em andamento" ou "erro de link"). Os dados simulados ficam em `frontend/src/test/`.

## 2. Capturar
Use o script de captura do projeto (`npm --prefix frontend run screenshot -- <rota> <largura> <arquivo>`, criado no item 13.02/13.04; se ainda não existir, crie-o em `frontend/scripts/` com Playwright, mantendo-o simples). Salve em `.claude/relatorios/fase-13/telas/` (pasta fora do Git). Não deixe processo de servidor rodando ao terminar.

## 3. Comparar
Abra **as duas imagens** (a do protótipo e a captura) e compare, nesta ordem:
1. Estrutura e hierarquia (o que está onde, tamanhos relativos).
2. Cores (fundo creme, cartões papel, azul-marinho, **no máximo um botão laranja**, chips de nível e de CI).
3. Tipografia (família, peso, tamanho; mono nas tags e no tipo).
4. Espaçamento, raios (20 px cartões, 12 px botões e campos, pílula nos chips) e bordas (sem sombras).
5. Textos (tom do doc 07, verbo primeiro nos botões, sem ponto final em rótulos).
6. Detalhes (ícones, linhas tracejadas do ticket, círculos de fundo).

## 4. Corrigir e repetir
Liste as diferenças como tabela (diferença, onde, correção). Corrija **no tema ou no componente** (nunca com valor solto), recapture e compare de novo. No máximo **3 rodadas**.

## 5. Entregar
Mostre ao Breno uma tabela curta: o que estava diferente, o que foi corrigido e **o que sobrou**, com o motivo (por exemplo, ícone que o protótipo não define). Não declare "idêntico": diga "fiel nos pontos acima" e aponte as dúvidas. Se a imagem do protótipo contradisser o doc 07, **pare e pergunte** qual vale.
