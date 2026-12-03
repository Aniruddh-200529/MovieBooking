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
    throw 'Docker was not found. Install Docker Desktop, then run .\start.ps1 again.'
}

$dockerDirectory = Split-Path -Parent $docker
if ($env:PATH -notlike "*$dockerDirectory*") {
    $env:PATH = "$dockerDirectory;$env:PATH"
}

$root = $PSScriptRoot
$requiredFiles = @(
    'docker-compose.yml',
    'backend/Dockerfile',
    'backend/pom.xml',
    'frontend/Dockerfile',
    'frontend/nginx.conf',
    'frontend/package-lock.json'
)
foreach ($relativePath in $requiredFiles) {
    if (-not (Test-Path -LiteralPath (Join-Path $root $relativePath) -PathType Leaf)) {
        throw "Required project file is missing: $relativePath"
    }
}

foreach ($setting in @(@{ Name = 'MYSQL_PORT'; Default = '3307' }, @{ Name = 'APP_PORT'; Default = '3001' })) {
    $value = if ([string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($setting.Name))) {
        $setting.Default
    } else {
        [Environment]::GetEnvironmentVariable($setting.Name)
    }
    $portNumber = 0
    if (-not [int]::TryParse($value, [ref]$portNumber) -or $portNumber -lt 1 -or $portNumber -gt 65535) {
        throw "$($setting.Name) must be a TCP port number between 1 and 65535."
    }
}

$engineOutput = & $docker info 2>&1
if ($LASTEXITCODE -ne 0) {
    Write-Host ($engineOutput | Out-String)
    throw 'Docker Engine is not ready. Start Docker Desktop and wait until it reports that the engine is running.'
}

Push-Location $root
try {
    Write-Host 'Checking Docker Compose configuration...'
    & $docker compose config --quiet
    if ($LASTEXITCODE -ne 0) {
        throw 'Compose configuration validation failed. Check docker-compose.yml and any values in your .env file.'
    }

    $resolvedConfigJson = & $docker compose config --format json 2>&1 | Out-String
    if ($LASTEXITCODE -ne 0) {
        throw 'Could not read the resolved Compose settings. Check docker-compose.yml and any values in your .env file.'
    }
    try {
        $resolvedConfig = $resolvedConfigJson | ConvertFrom-Json
    } catch {
        throw 'Could not parse the resolved Compose settings. Check docker-compose.yml and any values in your .env file.'
    }

    foreach ($binding in @(
        @{ Service = 'mysql'; Target = 3306; Name = 'MYSQL_PORT' },
        @{ Service = 'frontend'; Target = 80; Name = 'APP_PORT' }
    )) {
        $publishedPort = 0
        $portConfig = @($resolvedConfig.services.($binding.Service).ports | Where-Object { [int]$_.target -eq $binding.Target }) | Select-Object -First 1
        if (-not $portConfig -or -not [int]::TryParse([string]$portConfig.published, [ref]$publishedPort) -or $publishedPort -lt 1 -or $publishedPort -gt 65535) {
            throw "$($binding.Name) must resolve to a TCP port number between 1 and 65535 in the Compose environment (including .env)."
        }
    }

    if ($resolvedConfig.services.backend.environment.DB_URL -notmatch '^jdbc:mysql://mysql:3306/') {
        throw 'The backend Compose DB_URL must use the internal mysql:3306 service address.'
    }

    Write-Host 'Building and starting MySQL, backend, and frontend in Compose project moviebooking...'
    & $docker compose up --build --detach
    if ($LASTEXITCODE -ne 0) {
        Write-Host 'Startup diagnostics:'
        Write-Host '  docker compose ps --all'
        Write-Host '  docker compose logs --tail 100 mysql backend frontend'
        Write-Host 'Resolve any host port conflict by setting MYSQL_PORT (default 3307) or APP_PORT (default 3001), then run .\start.ps1 again.'
        throw 'Docker Compose could not start the required services. No containers or database volumes were removed.'
    }

    function Get-ServiceHealth([string]$Service) {
        $containerId = (& $docker compose ps --all --quiet $Service 2>&1 | Out-String).Trim()
        if ($LASTEXITCODE -ne 0) {
            throw "Could not inspect Compose service '$Service'."
        }
        if ([string]::IsNullOrWhiteSpace($containerId)) { return 'missing' }

        $health = (& $docker inspect --format '{{if .State.Health}}{{.State.Health.Status}}{{else}}{{.State.Status}}{{end}}' $containerId 2>&1 | Out-String).Trim()
        if ($LASTEXITCODE -ne 0) {
            throw "Could not read health for Compose service '$Service'."
        }
        return $health
    }

    function Wait-ServiceHealthy([string]$Service, [int]$TimeoutSeconds) {
        Write-Host "Waiting for $Service health..."
        $deadline = [DateTimeOffset]::Now.AddSeconds($TimeoutSeconds)
        while ([DateTimeOffset]::Now -lt $deadline) {
            $health = Get-ServiceHealth $Service
            if ($health -eq 'healthy') { return }
            if ($health -eq 'unhealthy' -or $health -eq 'exited' -or $health -eq 'dead') {
                throw "Compose service '$Service' entered state '$health'. Check logs with: docker compose logs --tail 100 $Service"
            }
            Start-Sleep -Seconds 2
        }
        throw "Timed out waiting for '$Service' to become healthy. Check logs with: docker compose logs --tail 100 $Service"
    }

    Wait-ServiceHealthy 'mysql' 120
    Wait-ServiceHealthy 'backend' 180

    $appPort = if ($env:APP_PORT) { $env:APP_PORT } else { '3001' }
    $frontendUrl = "http://localhost:$appPort"
    $deadline = [DateTimeOffset]::Now.AddSeconds(60)
    $siteReady = $false
    Write-Host 'Checking frontend and proxied API...'
    while ([DateTimeOffset]::Now -lt $deadline) {
        try {
            $page = Invoke-WebRequest -Uri $frontendUrl -TimeoutSec 4 -UseBasicParsing
            $catalogue = Invoke-WebRequest -Uri "$frontendUrl/api/movies" -TimeoutSec 4 -UseBasicParsing
            $docs = Invoke-WebRequest -Uri "$frontendUrl/v3/api-docs" -TimeoutSec 4 -UseBasicParsing
            if ($page.StatusCode -eq 200 -and $catalogue.StatusCode -eq 200 -and $docs.StatusCode -eq 200) {
                $siteReady = $true
                break
            }
        } catch {
            Start-Sleep -Seconds 2
        }
    }

    if (-not $siteReady) {
        Write-Host 'Startup diagnostics:'
        Write-Host '  docker compose ps --all'
        Write-Host '  docker compose logs --tail 100 mysql backend frontend'
        throw "The frontend, API, and Swagger checks did not all pass at $frontendUrl."
    }

    $mysqlPort = if ($env:MYSQL_PORT) { $env:MYSQL_PORT } else { '3307' }
    Write-Host 'CineReserve is ready.'
    Write-Host "Frontend: http://localhost:$appPort"
    Write-Host "Backend API: $frontendUrl/api (proxied to backend:8080)"
    Write-Host "Swagger UI: $frontendUrl/swagger-ui/index.html"
    Write-Host "MySQL host access: localhost:$mysqlPort (container port 3306)"
    Write-Host 'Stop safely and preserve the database volume with: docker compose stop'
    Write-Host 'View service logs with: docker compose logs -f'
    Start-Process $frontendUrl
} finally {
    Pop-Location
}
