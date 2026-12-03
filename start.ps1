$ErrorActionPreference = 'Stop'

$docker = (Get-Command docker.exe -ErrorAction SilentlyContinue).Source
if (-not $docker) {
    $dockerCandidates = @(
        (Join-Path $env:USERPROFILE 'AppData\Local\Programs\DockerDesktop\resources\bin\docker.exe'),
        (Join-Path $env:ProgramFiles 'Docker\Docker\resources\bin\docker.exe')
    )
    $docker = $dockerCandidates | Where-Object { Test-Path -LiteralPath $_ } | Select-Object -First 1
}
if (-not $docker) {
    throw 'Docker was not found. Install and start Docker Desktop, then run .\start.ps1 again.'
}
$dockerDirectory = Split-Path -Parent $docker
if ($env:PATH -notlike "*$dockerDirectory*") {
    $env:PATH = "$dockerDirectory;$env:PATH"
}

& $docker info *> $null
if ($LASTEXITCODE -ne 0) {
    throw 'Docker Desktop is not running. Start Docker Desktop, wait for it to be ready, then run .\start.ps1 again.'
}

Push-Location $PSScriptRoot
try {
    Write-Host 'Building and starting CineReserve (first startup can take a few minutes)...'
    & $docker compose up --build -d
    if ($LASTEXITCODE -ne 0) {
        throw 'Docker Compose could not start the app. Check the output above or run: docker compose logs'
    }

    $port = if ($env:APP_PORT) { $env:APP_PORT } else { '3000' }
    $url = "http://localhost:$port"
    $deadline = [DateTimeOffset]::Now.AddMinutes(3)
    $ready = $false

    while ([DateTimeOffset]::Now -lt $deadline) {
        try {
            $response = Invoke-WebRequest -Uri $url -TimeoutSec 3 -UseBasicParsing
            if ($response.StatusCode -eq 200) {
                $ready = $true
                break
            }
        } catch {
            Start-Sleep -Seconds 2
        }
    }

    if (-not $ready) {
        & $docker compose ps
        throw "CineReserve did not become ready at $url. Check logs with: docker compose logs -f"
    }

    Write-Host "CineReserve is ready at $url"
    Write-Host 'Demo admin: admin@cinereserve.local / CineReserve-Local-2026!'
    Write-Host 'Stop the app with: docker compose down'
    Start-Process $url
} finally {
    Pop-Location
}
