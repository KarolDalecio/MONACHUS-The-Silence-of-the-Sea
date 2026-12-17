param(
    [ValidateSet('ascii', 'pontilhismo', 'areia')]
    [string]$Estilo = 'ascii',
    [switch]$Monocromatico
)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$suffix = if ($Monocromatico) { "mono" } else { "cores" }
$folder = "frames_${Estilo}_$suffix"
$extra = if ($Monocromatico) { @("--mono") } else { @() }
New-Item -ItemType Directory -Force $folder | Out-Null
java -jar MONACHUS.jar --frames $folder --style $Estilo --seconds 15 @extra
if ($LASTEXITCODE -ne 0) { throw 'Falha na geracao dos quadros.' }
ffmpeg -y -framerate 20 -i "$folder/frame_%04d.png" -c:v libx264 -crf 21 -preset medium -pix_fmt yuv420p "MONACHUS_${Estilo}_$suffix.mp4"
if ($LASTEXITCODE -ne 0) { throw 'Falha ao gerar MP4. Instale o FFmpeg e adicione ao PATH.' }
Write-Host "Pronto: MONACHUS_$Estilo.mp4"
