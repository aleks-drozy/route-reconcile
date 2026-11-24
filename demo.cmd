@echo off
rem The repo root is passed to Main, so a file given on the command line is found from the current folder.
rem The first run compiles the main sources once with the JDK's own compiler (no Maven, no network) into
rem target\demo-classes and keeps the copy of the sources it compiled in target\demo-sources. Later runs start from
rem the compiled classes and compile again when a source file is new, removed or newer than that copy.
rem Labels, not blocks: an "exit /b 3" inside a parenthesised block can leave the exit code at 0.
setlocal
set "src=%~dp0src\main\java"
set "out=%~dp0target\demo-classes"
set "copy=%~dp0target\demo-sources"
set "next=%~dp0target\demo-sources-next"
set "findexe=%SystemRoot%\System32\find.exe"
set "javac=java -m jdk.compiler/com.sun.tools.javac.Main"
if not exist "%out%\routes\Main.class" goto compile
if not exist "%copy%\routes\Main.java" goto compile
for /f %%n in ('xcopy "%src%" "%copy%" /D /L /E /I /Y ^| "%findexe%" /c /i ".java"') do if not "%%n"=="0" goto compile
for /f %%n in ('xcopy "%copy%" "%src%" /D /L /E /I /Y ^| "%findexe%" /c /i ".java"') do if "%%n"=="0" goto run
:compile
java "%~dp0tools\JavaCheck.java" || exit /b 3
for %%d in ("%out%" "%copy%" "%next%") do if exist "%%~d" rd /s /q "%%~d"
xcopy "%src%" "%next%" /E /I /Q /Y >nul || exit /b 3
%javac% --release 21 -encoding UTF-8 -d "%out%" -sourcepath "%src%" "%src%\routes\Main.java" || exit /b 3
move "%next%" "%copy%" >nul || exit /b 3
:run
java "-Droutes.root=%~dp0." -cp "%out%" routes.Main %*
