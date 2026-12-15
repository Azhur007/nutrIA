# Cria o arquivo .env da demonstração a partir do .env.example, com senhas aleatórias.
$ErrorActionPreference = "Stop"
$raiz = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$destino = Join-Path $raiz ".env"
if (Test-Path $destino) { exit 0 }
function Aleatorio([int]$bytes) {
    $b = New-Object byte[] $bytes
    [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b)
    return ($b | ForEach-Object { $_.ToString("x2") }) -join ""
}
$texto = [System.IO.File]::ReadAllText((Join-Path $raiz ".env.example"), [System.Text.Encoding]::UTF8)
$linhas = $texto -split "`r?`n" | ForEach-Object {
    if ($_ -match '^(POSTGRES_PASSWORD|DB_MIGRATOR_PASSWORD|DB_APP_PASSWORD)=') { "$($Matches[1])=$(Aleatorio 24)" }
    elseif ($_ -match '^IA_CHAVE=') { "IA_CHAVE=$(Aleatorio 32)" }
    else { $_ }
}
[System.IO.File]::WriteAllText($destino, ($linhas -join "`n"), (New-Object System.Text.UTF8Encoding $false))
Write-Host "Arquivo .env criado com senhas aleatorias."
