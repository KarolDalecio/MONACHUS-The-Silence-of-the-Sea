$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
New-Item -ItemType Directory -Force build | Out-Null
javac --release 17 -encoding UTF-8 -d build src/Monachus.java
if ($LASTEXITCODE -ne 0) { throw 'Falha ao compilar o Java.' }
Copy-Item assets/*.txt build/ -Force
jar --create --file MONACHUS.jar --main-class Monachus -C build .
if ($LASTEXITCODE -ne 0) { throw 'Falha ao montar o JAR.' }
Write-Host 'MONACHUS.jar compilado. Execute ABRIR_SEM_TERMINAL.vbs.'
