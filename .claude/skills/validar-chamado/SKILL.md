---
name: validar-chamado
description: Valida um chamado do piloto contra o checklist do docs/02 (estrutura, chamado.yml, TICKET, histórico neutro, testes num clone limpo, solução de referência). Uso - /validar-chamado NNN
argument-hint: "NNN [--repete N]"
---

# /validar-chamado

Valida o chamado `$ARGUMENTS` (número com 3 dígitos, por exemplo `002`).

1. Rode `.claude/scripts/validar-chamado.sh $ARGUMENTS` e leia a saída inteira.
2. Mostre ao Breno uma tabela curta: cada verificação, OK / FALHA / AVISO.
3. Para cada FALHA, explique em uma linha a causa provável e o arquivo a corrigir. Corrija só se o Breno pediu a correção; se este comando foi chamado de dentro de `/criar-chamado`, corrija e rode de novo.
4. Para AVISO de "possíveis pistas", mostre as linhas e diga se são pista real ou falso alarme.
5. Termine com o veredito do script (APROVADO / REPROVADO). Nunca diga "aprovado" sem ter rodado o script.

Dicas: para BUG de concorrência ou que dependa de tempo, rode com `--repete 10`: o teste do bug precisa falhar **sempre**, não "às vezes".
O script só olha o que foi **commitado**: ele clona a pasta, exatamente como o "Use this template" faria.
