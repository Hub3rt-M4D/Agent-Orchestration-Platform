#!/usr/bin/env bash
# rag-service demo: upload → index → ask
#
# Usage:
#   ./demo/run.sh                              # uses demo/sample.txt + demo/queries.json
#   ./demo/run.sh path/to/file.pdf             # custom sample
#   ./demo/run.sh file.pdf path/to/queries.json
#   RAG_URL=http://other-host:8410 ./demo/run.sh
#
# Requires: curl, python3 (no jq dependency).

set -euo pipefail

BASE_URL="${RAG_URL:-http://localhost:8410}"
DEMO_DIR="$(cd "$(dirname "$0")" && pwd)"
SAMPLE="${1:-$DEMO_DIR/sample.txt}"
QUERIES_FILE="${2:-$DEMO_DIR/queries.json}"

G='\033[0;32m'; Y='\033[1;33m'; C='\033[0;36m'; R='\033[0;31m'; N='\033[0m'

[[ -f "$SAMPLE" ]]       || { echo -e "${R}sample not found: $SAMPLE${N}";       exit 1; }
[[ -f "$QUERIES_FILE" ]] || { echo -e "${R}queries not found: $QUERIES_FILE${N}"; exit 1; }

# Tiny JSON helper: pipe stdin → python expression.
jget() { python3 -c "import json,sys; print(json.load(sys.stdin)$1)"; }

echo -e "${Y}━━ rag-service demo ━━${N}"
echo "  service: $BASE_URL"
echo "  sample:  $SAMPLE"
echo "  queries: $QUERIES_FILE"
echo ""

# ── 1. Upload ──────────────────────────────────────────────────────────
echo -e "${Y}[1/4] Uploading...${N}"
DOC_ID=$(curl -sSf -X POST -F "file=@$SAMPLE" "$BASE_URL/v1/documents" | jget "['document_id']")
echo -e "      document_id: ${C}$DOC_ID${N}"

# ── 2. Wait for indexing ───────────────────────────────────────────────
echo -e "${Y}[2/4] Indexing...${N}"
for _ in $(seq 1 60); do
  RESP=$(curl -sSf "$BASE_URL/v1/documents/$DOC_ID")
  STATUS=$(echo "$RESP" | jget "['status']")
  case "$STATUS" in
    ready)
      CHUNKS=$(echo "$RESP" | jget "['chunks_count']")
      echo -e "      ${G}✓ ready (${CHUNKS} chunks indexed)${N}"
      break
      ;;
    failed)
      ERR=$(echo "$RESP" | jget "['error_message']")
      echo -e "      ${R}✗ failed: $ERR${N}"
      exit 1
      ;;
  esac
  printf "."
  sleep 2
done

# ── 3. Ask each query ──────────────────────────────────────────────────
echo ""
echo -e "${Y}[3/4] Running queries${N} (LLM may take 10-60s per call on CPU)"

# Read queries into an array — portable for bash 3.2+ (macOS default).
QUERIES=()
while IFS= read -r line; do
  QUERIES+=("$line")
done < <(python3 -c "import json,sys; [print(q) for q in json.load(open(sys.argv[1]))]" "$QUERIES_FILE")

IDX=0
for QUERY in "${QUERIES[@]}"; do
  IDX=$((IDX + 1))
  echo ""
  echo -e "${C}── query $IDX/${#QUERIES[@]} ──${N}"
  echo -e "${Y}Q:${N} $QUERY"

  PAYLOAD=$(python3 -c "import json,sys; print(json.dumps({'query':sys.argv[1],'similarity_threshold':0.5}))" "$QUERY")
  RESP=$(curl -sSf -X POST -H "Content-Type: application/json" -d "$PAYLOAD" "$BASE_URL/v1/ask")
  ANSWER=$(echo "$RESP" | jget "['answer']")
  TOTAL=$(echo "$RESP" | jget "['token_usage']['total_tokens']")
  CITED=$(echo "$RESP" | jget "['cited_chunks'].__len__()")

  echo -e "${G}A:${N} $ANSWER"
  echo -e "    ${C}tokens:${N} $TOTAL    ${C}cited:${N} $CITED chunk(s)"
done

# ── 4. Cleanup ─────────────────────────────────────────────────────────
echo ""
echo -e "${Y}[4/4] Cleaning up...${N}"
curl -sSf -o /dev/null -X DELETE "$BASE_URL/v1/documents/$DOC_ID"
echo -e "${G}━━ demo complete ━━${N}"
