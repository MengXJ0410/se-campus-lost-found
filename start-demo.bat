@echo off
chcp 936 >nul
title 量寻失物招领 - 一键启动
cd /d "%~dp0"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\demo-ui.ps1"
if errorlevel 1 pause
