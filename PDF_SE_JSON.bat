@echo off
chcp 65001 >nul
title PDF se Tafseer JSON
cd /d "%~dp0"

rem ---- Python dhoondo (py launcher ya python) ----
set "PY="
where py >nul 2>nul && set "PY=py -3"
if not defined PY (
  where python >nul 2>nul && set "PY=python"
)
if not defined PY (
  echo.
  echo  Python nahi mila.
  echo  https://www.python.org/downloads/ se Python install karein
  echo  aur install ke waqt "Add python.exe to PATH" par tick lagayein.
  echo.
  pause
  exit /b 1
)

rem ---- pdfplumber (pehli dafa install hoga) ----
%PY% -c "import pdfplumber" 2>nul
if errorlevel 1 (
  echo pdfplumber install ho raha hai, ek dafa ka kaam hai...
  %PY% -m pip install --user pdfplumber
)

rem ---- Window kholo (PDF ko is file par drag karein to woh pehle se chuni hogi) ----
%PY% tools\pdf_tafsir_gui.py %*
if errorlevel 1 pause
