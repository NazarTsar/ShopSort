@echo off
chcp 65001 >nul
cd /d "%~dp0backend"
echo ============================================
echo  ShopSort backend (AI-сервер)
echo  Не закривайте це вікно, поки працює застосунок.
echo  Зупинити: Ctrl+C або закрити вікно.
echo ============================================
if not exist ".venv\Scripts\python.exe" (
  echo Створюю віртуальне середовище Python...
  python -m venv .venv
  .venv\Scripts\python -m pip install -r requirements.txt
)
start "" http://127.0.0.1:8000/docs
.venv\Scripts\python -m uvicorn app.main:app --host 0.0.0.0 --port 8000
pause
