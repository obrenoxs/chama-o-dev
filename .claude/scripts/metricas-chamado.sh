#!/usr/bin/env bash
# Métricas objetivas de cada chamado do piloto, para embasar os critérios de nível (D-06, D-07).
# Uso: .claude/scripts/metricas-chamado.sh   (lê chamados-piloto/)
set -u
RAIZ=$(git rev-parse --show-toplevel 2>/dev/null || pwd)
BASE="$RAIZ/chamados-piloto"
printf '| %-4s | %-6s | %-8s | %-7s | %-10s | %-8s | %-7s | %-14s |\n' "N" "Tipo" "Nível" "Classes" "Linhas main" "Testes" "Tags" "Solução(arq/+/-)"
printf '|------|--------|----------|---------|------------|----------|---------|----------------|\n'
for d in "$BASE"/chamado-*/; do
  [ -d "$d" ] || continue
  n=$(basename "$d" | sed -E 's/chamado-([0-9]+)-.*/\1/')
  y="$d/chamado.yml"
  tipo=$(grep -E '^tipo:' "$y" | sed -E 's/^tipo:[[:space:]]*([A-Z]+).*/\1/')
  nivel=$(grep -E '^nivel:' "$y" | sed -E 's/^nivel:[[:space:]]*([A-Z]+).*/\1/')
  tags=$(grep -E '^tags:' "$y" | tr ',' '\n' | wc -l)
  classes=$(find "$d/src/main" -name '*.java' 2>/dev/null | wc -l)
  linhas=$(find "$d/src/main" -name '*.java' -exec cat {} + 2>/dev/null | wc -l)
  testes=$(grep -rhoE '@Test|@ParameterizedTest' "$d/src/test" 2>/dev/null | wc -l)
  sol="$BASE/_solucoes/$n/solution.patch"
  if [ -f "$sol" ]; then
    stat=$(git apply --numstat "$sol" 2>/dev/null | awk '{a+=$1; r+=$2; f++} END {printf "%d/%d/%d", f, a, r}')
  else stat="sem patch"; fi
  printf '| %-4s | %-6s | %-8s | %-7s | %-10s | %-8s | %-7s | %-14s |\n' "$n" "$tipo" "$nivel" "$classes" "$linhas" "$testes" "$tags" "$stat"
done
