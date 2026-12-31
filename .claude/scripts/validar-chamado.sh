#!/usr/bin/env bash
# Valida um chamado do piloto contra o checklist do docs/02 (seção 9).
# Uso: .claude/scripts/validar-chamado.sh <NNN> [--repete N]
# Roda os testes numa CÓPIA LIMPA clonada do git (só o que foi commitado conta).
set -u

if [ $# -lt 1 ]; then echo "uso: $0 <NNN> [--repete N]"; exit 2; fi
N=$(printf '%03d' "$((10#$1))"); shift
REPETE=1
if [ "${1:-}" = "--repete" ]; then REPETE="${2:-1}"; fi

RAIZ=$(git rev-parse --show-toplevel 2>/dev/null || pwd)
BASE="$RAIZ/chamados-piloto"
DIR=$(ls -d "$BASE"/chamado-"$N"-* 2>/dev/null | head -1)
SOL="$BASE/_solucoes/$N"
TAGS_OFICIAIS="jpa relacionamentos consultas transacoes paginacao n-mais-1 rest validacao tratamento-de-excecoes dto status-http regras-de-negocio maquina-de-estados calculos-financeiros autenticacao autorizacao testes-unitarios testes-de-integracao mockito colecoes streams datas-e-horas bigdecimal concorrencia refatoracao solid logs"

FAIL=0; WARN=0
ok()   { echo "  [OK]   $*"; }
fail() { echo "  [FALHA] $*"; FAIL=$((FAIL+1)); }
warn() { echo "  [AVISO] $*"; WARN=$((WARN+1)); }

echo "== Validando chamado $N =="
if [ -z "$DIR" ]; then fail "pasta chamados-piloto/chamado-$N-* não existe"; echo "Resultado: $FAIL falha(s)"; exit 1; fi
echo "pasta: ${DIR#$RAIZ/}"

echo "-- Estrutura"
for f in README.md chamado.yml pom.xml mvnw .github/workflows/ci.yml docs/TICKET.md docs/EMPRESA.md docs/ARQUITETURA.md docs/CONVENCOES.md src/main/resources/application.properties; do
  [ -f "$DIR/$f" ] && ok "$f" || fail "falta $f"
done
ls "$DIR"/docs/adr/*.md >/dev/null 2>&1 && ok "pelo menos um ADR" || fail "falta ADR em docs/adr/"
[ -f "$DIR/.gitignore" ] && grep -q "target" "$DIR/.gitignore" && ok ".gitignore ignora target/" || fail ".gitignore ausente ou sem target/"

echo "-- chamado.yml"
YML="$DIR/chamado.yml"
if [ -f "$YML" ]; then
python3 -I - "$YML" "$N" "$TAGS_OFICIAIS" <<'PY' || FAIL=$((FAIL+1))
import re, sys
path, n, oficiais = sys.argv[1], int(sys.argv[2]), sys.argv[3].split()
d = {}
for linha in open(path, encoding="utf-8"):
    linha = linha.split("#")[0].rstrip()
    m = re.match(r"^([\w-]+):\s*(.*)$", linha)
    if m: d[m.group(1)] = m.group(2).strip()
erros = []
for k in ["id","titulo","descricao-curta","tipo","nivel","tags","java","tempo-estimado-horas","empresa"]:
    if not d.get(k): erros.append(f"campo ausente ou vazio: {k}")
if d.get("id","").isdigit() and int(d["id"]) != n: erros.append(f"id {d['id']} difere do número {n}")
if d.get("tipo") not in ("FEATURE","BUG"): erros.append("tipo deve ser FEATURE ou BUG")
if d.get("nivel") not in ("FACIL","MEDIO","DIFICIL"): erros.append("nivel deve ser FACIL, MEDIO ou DIFICIL")
if d.get("java") != "25": erros.append("java deve ser 25")
tags = [t.strip() for t in d.get("tags","").strip("[]").split(",") if t.strip()]
if not 2 <= len(tags) <= 4: erros.append(f"precisa de 2 a 4 tags (tem {len(tags)})")
for t in tags:
    if t not in oficiais: erros.append(f"tag fora da lista oficial: {t}")
for e in erros: print(f"  [FALHA] chamado.yml: {e}")
if not erros: print(f"  [OK]   chamado.yml válido ({d['tipo']}, {d['nivel']}, tags: {', '.join(tags)})")
sys.exit(1 if erros else 0)
PY
  TIPO=$(grep -E '^tipo:' "$YML" | head -1 | sed -E 's/^tipo:[[:space:]]*([A-Z]+).*/\1/')
  EMP=$(grep -E '^empresa:' "$YML" | head -1 | sed -E 's/^empresa:[[:space:]]*//; s/[[:space:]]*#.*//')
  DUP=0
  for outro in "$BASE"/chamado-*/chamado.yml; do
    [ "$outro" = "$YML" ] && continue
    e2=$(grep -E '^empresa:' "$outro" | head -1 | sed -E 's/^empresa:[[:space:]]*//; s/[[:space:]]*#.*//')
    [ -n "$EMP" ] && [ "$e2" = "$EMP" ] && DUP=1
  done
  [ "$DUP" = 0 ] && ok "empresa única entre os chamados" || fail "empresa repetida: $EMP"
else
  TIPO=""
fi

echo "-- TICKET.md"
T="$DIR/docs/TICKET.md"
if [ -f "$T" ]; then
  grep -q "CA-01" "$T" && ok "critérios de aceite numerados (CA-01...)" || fail "TICKET.md sem CA-01"
  grep -qi "fora de escopo" "$T" && ok "seção Fora de escopo" || fail "falta seção Fora de escopo"
  grep -qi "restri" "$T" && ok "seção Restrições" || fail "falta seção Restrições"
  if [ "$TIPO" = "FEATURE" ]; then
    grep -qiE "testes automatizados" "$T" && ok "CA de testes automatizados (FEATURE)" || fail "FEATURE sem critério 'possui testes automatizados'"
  fi
  grep -qi "pista" "$T" && ok "seção de pista (recolhida)" || warn "sem seção 'Precisa de uma pista?'"
  grep -qiE "<details" "$T" || warn "pista não está recolhida (<details>)"
fi

echo "-- Git"
if [ -d "$DIR/.git" ]; then
  BR=$(git -C "$DIR" rev-parse --abbrev-ref HEAD 2>/dev/null)
  [ "$BR" = "main" ] && ok "branch main" || fail "branch atual é '$BR', esperado main"
  [ -z "$(git -C "$DIR" status --porcelain)" ] && ok "árvore limpa (tudo commitado)" || fail "há arquivos não commitados"
  BAD=0
  while IFS= read -r msg; do
    echo "$msg" | grep -qE '^(chore|test|docs|ci)(\([a-z-]+\))?: ' || { fail "mensagem fora do padrão neutro: $msg"; BAD=1; }
    echo "$msg" | grep -qiE 'fix|bug|corrig|defeito|erro|conserta' && { fail "mensagem menciona correção/defeito: $msg"; BAD=1; }
  done < <(git -C "$DIR" log --format=%s)
  [ "$BAD" = 0 ] && ok "histórico neutro ($(git -C "$DIR" rev-list --count HEAD) commit(s))"
  MODE=$(git -C "$DIR" ls-files -s mvnw | cut -d' ' -f1)
  [ "$MODE" = "100755" ] && ok "mvnw executável no Git (100755)" || fail "mvnw com modo '$MODE' (esperado 100755)"
else
  fail "pasta não é um repositório git"
fi

echo "-- Pistas no código"
PISTAS=$(grep -rniE 'FIXME|BUG:|// *bug|aqui (está|esta) o (erro|defeito)|defeito|solução|solucao' "$DIR/src" "$DIR/README.md" 2>/dev/null | head -5)
[ -z "$PISTAS" ] && ok "nenhuma pista óbvia em src/ e README" || { warn "possíveis pistas (revise):"; echo "$PISTAS" | sed 's/^/           /'; }

# --- Testes ---------------------------------------------------------------
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT

roda_testes() { # $1 = pasta do projeto; escreve falhas em $TMP/falhas.txt; retorna 0 se achou relatórios
  rm -rf "$1/target"
  ( cd "$1" && ./mvnw -B -q test >"$TMP/mvn.log" 2>&1 )
  python3 -I - "$1/target/surefire-reports" >"$TMP/falhas.txt" <<'PY'
import sys, glob, xml.etree.ElementTree as ET
pasta = sys.argv[1]
arqs = glob.glob(pasta + "/TEST-*.xml")
if not arqs: print("SEM_RELATORIOS"); sys.exit(0)
total = 0
for a in arqs:
    for tc in ET.parse(a).getroot().iter("testcase"):
        total += 1
        if tc.find("failure") is not None or tc.find("error") is not None:
            print(tc.get("classname").split(".")[-1] + "#" + tc.get("name").replace("()", ""))
print(f"TOTAL={total}")
PY
}

echo "-- Teste de usuário (clone limpo do que foi commitado)"
if [ -d "$DIR/.git" ]; then
  git clone -q "$DIR" "$TMP/usuario" 2>/dev/null || fail "git clone falhou"
  if [ -d "$TMP/usuario" ]; then
    ESPERADO=""
    [ -f "$SOL/validacao.properties" ] && ESPERADO=$(grep -E '^expected-failing=' "$SOL/validacao.properties" | cut -d= -f2-)
    [ "$TIPO" = "BUG" ] && [ -z "$ESPERADO" ] && fail "BUG sem expected-failing em _solucoes/$N/validacao.properties"
    for i in $(seq 1 "$REPETE"); do
      INI=$(date +%s)
      roda_testes "$TMP/usuario"
      FIM=$(date +%s)
      if grep -q SEM_RELATORIOS "$TMP/falhas.txt"; then
        fail "execução $i: sem relatórios de teste (erro de compilação?). Últimas linhas do log:"; tail -5 "$TMP/mvn.log" | sed 's/^/           /'; break
      fi
      FALHAS=$(grep -v '^TOTAL=' "$TMP/falhas.txt" | sort | tr '\n' ' ' | sed 's/ $//')
      TOTAL=$(grep '^TOTAL=' "$TMP/falhas.txt" | cut -d= -f2)
      if [ "$TIPO" = "BUG" ]; then
        [ "$FALHAS" = "$ESPERADO" ] && ok "execução $i/$REPETE: só falha o teste do bug ($FALHAS) de $TOTAL testes, $((FIM-INI))s" || fail "execução $i/$REPETE: falhas = [$FALHAS], esperado = [$ESPERADO]"
      elif [ "$TIPO" = "FEATURE" ]; then
        [ -z "$FALHAS" ] && ok "execução $i/$REPETE: $TOTAL testes passam, $((FIM-INI))s" || fail "execução $i/$REPETE: FEATURE com falhas: [$FALHAS]"
      fi
    done
  fi
fi

echo "-- Solução de referência (em cópia, nunca no repositório do chamado)"
if [ -f "$SOL/solution.patch" ] && [ -d "$DIR/.git" ]; then
  git clone -q "$DIR" "$TMP/solucao" 2>/dev/null
  if ( cd "$TMP/solucao" && git apply --whitespace=nowarn "$SOL/solution.patch" ) 2>"$TMP/apply.log"; then
    ok "patch aplicado"
    roda_testes "$TMP/solucao"
    if grep -q SEM_RELATORIOS "$TMP/falhas.txt"; then fail "solução não compila"; tail -5 "$TMP/mvn.log" | sed 's/^/           /'
    else
      FALHAS=$(grep -v '^TOTAL=' "$TMP/falhas.txt" | tr '\n' ' ')
      TOTAL=$(grep '^TOTAL=' "$TMP/falhas.txt" | cut -d= -f2)
      [ -z "$FALHAS" ] && ok "com a solução, todos os $TOTAL testes passam" || fail "com a solução ainda falham: $FALHAS"
    fi
  else
    fail "patch não aplica: $(head -2 "$TMP/apply.log" | tr '\n' ' ')"
  fi
else
  fail "falta _solucoes/$N/solution.patch"
fi

echo
if [ "$FAIL" -eq 0 ]; then echo "RESULTADO: APROVADO ($WARN aviso(s))"; exit 0; fi
echo "RESULTADO: REPROVADO ($FAIL falha(s), $WARN aviso(s))"; exit 1
