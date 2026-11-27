@echo off
REM ==============================================================
REM  Executa os testes contra o codigo ORIGINAL e o REVISADO
REM  e salva a saida em evidencias\
REM  Uso: dentro da pasta atividade-caixa-branca, rode:
REM        testes\executar-testes.bat
REM ==============================================================
cd /d "%~dp0.."

if not exist build\original mkdir build\original
if not exist build\revisado mkdir build\revisado

echo.
echo ===== 1) Compilando ORIGINAL + testes =====
javac -encoding UTF-8 -d build\original original\ProcessadorPedidos.java testes\TestesProcessadorPedidos.java
if errorlevel 1 goto erro

echo ===== 2) Compilando REVISADO + testes =====
javac -encoding UTF-8 -d build\revisado revisado\ProcessadorPedidos.java testes\TestesProcessadorPedidos.java
if errorlevel 1 goto erro

echo.
echo ===== 3) Executando testes no ORIGINAL =====
java -cp build\original TestesProcessadorPedidos > evidencias\saida-testes-original.txt
type evidencias\saida-testes-original.txt

echo.
echo ===== 4) Executando testes no REVISADO =====
java -cp build\revisado TestesProcessadorPedidos > evidencias\saida-testes-revisado.txt
type evidencias\saida-testes-revisado.txt

echo.
echo Saidas salvas em evidencias\saida-testes-original.txt e evidencias\saida-testes-revisado.txt
goto fim

:erro
echo ERRO DE COMPILACAO. Verifique se o JDK esta instalado (javac -version).

:fim
