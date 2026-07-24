$partsDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$partsDir = Join-Path $partsDir "parts"
$output = Join-Path $partsDir "..\mods.zip"
if (!(Test-Path $partsDir)) { Write-Host "Папка parts не найдена"; exit 1 }
$files = @(Get-ChildItem "$partsDir\mods.part*" | Sort-Object Name)
if ($files.Count -eq 0) { Write-Host "Файлы mods.part* не найдены в parts/"; exit 1 }
Write-Host "Сборка mods.zip из $($files.Count) частей..."
$stream = [IO.File]::OpenWrite($output)
foreach ($f in $files) {
    $data = [IO.File]::ReadAllBytes($f.FullName)
    $stream.Write($data, 0, $data.Length)
    Write-Host "  + $($f.Name)"
}
$stream.Close()
Write-Host "Готово: $output"
