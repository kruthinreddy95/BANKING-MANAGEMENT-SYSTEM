#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────────────────
#  SOUND Banking — OCR Microservice startup script
#  Port: 5002
# ─────────────────────────────────────────────────────────────────────────────
set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

VENV_DIR="venv"

# Create virtual environment if it doesn't exist
if [ ! -d "$VENV_DIR" ]; then
    echo "Creating Python virtual environment …"
    python3 -m venv "$VENV_DIR"
fi

# Activate venv
source "$VENV_DIR/bin/activate"

# Install / upgrade dependencies
echo "Installing OCR service dependencies …"
pip install --quiet --upgrade pip
pip install --quiet -r requirements.txt

echo ""
echo "═══════════════════════════════════════════════════════"
echo "  SOUND Banking OCR Microservice"
echo "  URL  : http://localhost:5002"
echo "  Docs : http://localhost:5002/docs"
echo "  Health: http://localhost:5002/api/ocr/health"
echo "═══════════════════════════════════════════════════════"
echo ""

# Start FastAPI server
uvicorn app:app --host 0.0.0.0 --port 5002 --reload
