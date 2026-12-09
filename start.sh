#!/bin/bash
# Banking System — One-Command Startup Script
# Starts: Python AI Service (5001) + OCR Microservice (5002) + Java Web Server (8080) + Java Desktop App

echo "================================================="
echo "  🚀 SOUND Banking — Starting All Services..."
echo "================================================="

# ── Kill any previously running instances ─────────────────────────────────────
echo "⏹  Stopping any old processes..."
lsof -ti :8080 | xargs kill -9 2>/dev/null || true
lsof -ti :5001 | xargs kill -9 2>/dev/null || true
lsof -ti :5002 | xargs kill -9 2>/dev/null || true
pkill -f "ai-service/app.py"   2>/dev/null || true
pkill -f "ocr-service/app.py"  2>/dev/null || true
pkill -f "bank.web.WebServer"  2>/dev/null || true
pkill -f "bank.ui.LoginFrame"  2>/dev/null || true
sleep 1

mkdir -p logs

# ── 1. Python AI Microservice (Face Verification) ─────────────────────────────
echo ""
echo "[1/4] 🐍 Launching Python AI Service on http://localhost:5001..."
cd "$(dirname "$0")/ai-service"
if [ ! -d "venv" ]; then
    python3 -m venv venv
    source venv/bin/activate
    pip install --quiet -r requirements.txt
else
    source venv/bin/activate
fi
python app.py > ../logs/ai-service.log 2>&1 &
AI_PID=$!
cd ..

echo "      Waiting for AI service to initialise..."
sleep 4

# ── 2. OCR Microservice (Aadhaar / ID Document Parsing) ───────────────────────
echo "[2/4] 📄 Launching OCR Microservice on http://localhost:5002..."
cd "$(dirname "$0")/ocr-service"
if [ ! -d "venv" ]; then
    python3 -m venv venv
    source venv/bin/activate
    pip install --quiet -r requirements.txt
else
    source venv/bin/activate
fi
python app.py > ../logs/ocr-service.log 2>&1 &
OCR_PID=$!
cd ..

echo "      Waiting for OCR service to initialise..."
sleep 3

# ── 3. Java Web Server ────────────────────────────────────────────────────────
echo "[3/4] 🌐 Launching Java Web Server on http://localhost:8080..."
mvn exec:java -Dexec.mainClass="bank.web.WebServer" > logs/web-server.log 2>&1 &
WEB_PID=$!

echo "      Waiting for Web Server to initialise..."
sleep 3

# ── 4. Java Desktop App ───────────────────────────────────────────────────────
echo "[4/4] 🖥  Launching Java Desktop App (Swing Login Window)..."
mvn exec:java -Dexec.mainClass="bank.ui.LoginFrame" > logs/desktop-app.log 2>&1 &
APP_PID=$!

# ── Summary ───────────────────────────────────────────────────────────────────
echo ""
echo "================================================="
echo "  ✅ AI Service   (Face Auth) → http://localhost:5001"
echo "  ✅ OCR Service  (Aadhaar)   → http://localhost:5002"
echo "  ✅ Web Banking App (8080)   → http://localhost:8080"
echo "  ✅ Desktop App (Swing UI)   → Login window opened"
echo ""
echo "  API Docs:"
echo "    AI  Swagger  → http://localhost:5001/docs"
echo "    OCR Swagger  → http://localhost:5002/docs"
echo "    OCR Health   → http://localhost:5002/api/ocr/health"
echo ""
echo "  Logs:"
echo "    AI Service   → logs/ai-service.log"
echo "    OCR Service  → logs/ocr-service.log"
echo "    Web Server   → logs/web-server.log"
echo "    Desktop App  → logs/desktop-app.log"
echo ""
echo "  Press Ctrl+C to stop all services."
echo "================================================="

# ── Keep script alive — kill all children on Ctrl+C ──────────────────────────
trap "echo ''; echo 'Stopping all services...'; kill $AI_PID $OCR_PID $WEB_PID $APP_PID 2>/dev/null; exit 0" INT TERM

wait $WEB_PID
