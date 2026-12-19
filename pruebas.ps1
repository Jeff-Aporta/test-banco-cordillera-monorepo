
# #7 pruebas y rendimiento
$ErrorActionPreference = 'Continue'

$raiz = Split-Path -Parent $MyInvocation.MyCommand.Path
$backend = Join-Path $raiz 'backend'
$frontend = Join-Path $raiz 'frontend'
$log = Join-Path $raiz 'target-pruebas.log'

function Escribir([string]$mensaje) {
    Write-Host "[pruebas] $mensaje"
}

function Terminar([int]$codigo) {
    if ($codigo -ne 0) {
        Write-Host "[pruebas] FALLO (codigo $codigo). Log: $log"
    } else {
        Write-Host "[pruebas] TODO EN VERDE"
    }
    exit $codigo
}

if (-not $env:JAVA_HOME) {
    $candidatos = Get-ChildItem 'C:\Program Files\Eclipse Adoptium' -Directory -ErrorAction SilentlyContinue |
        Sort-Object Name -Descending |
        Where-Object { $_.Name -like 'jdk-21*' }
    if ($candidatos) {
        $env:JAVA_HOME = $candidatos[0].FullName
    }
}
if (-not $env:JAVA_HOME -or -not (Test-Path (Join-Path $env:JAVA_HOME 'bin\java.exe'))) {
    Escribir 'Falta JAVA_HOME (JDK 21). Instalalo con: winget install EclipseAdoptium.Temurin.21.JDK'
    Terminar 1
}
Escribir "JAVA_HOME: $env:JAVA_HOME"

if (-not (Test-Path (Join-Path $frontend 'node_modules'))) {
    Escribir 'Instalando dependencias del frontend (npm ci)...'
    Push-Location $frontend
    npm ci
    if ($LASTEXITCODE -ne 0) { Pop-Location; Terminar $LASTEXITCODE }
    Pop-Location
}

Remove-Item $log -ErrorAction SilentlyContinue

Escribir '1/3 - Pruebas unitarias del backend (mvnw test)...'
Push-Location $backend
# #5.1 prueba por regla y código
& .\mvnw.cmd test 2>&1 | Tee-Object -FilePath $log -Append | Select-Object -Last 15
$codigo = $LASTEXITCODE
Pop-Location
if ($codigo -ne 0) { Terminar $codigo }

Escribir '2/3 - Pruebas unitarias del frontend (npm run test:ci)...'
Push-Location $frontend
# #10 validación cliente y servidor
npm run test:ci 2>&1 | Tee-Object -FilePath $log -Append | Select-Object -Last 15
$codigo = $LASTEXITCODE
Pop-Location
if ($codigo -ne 0) { Terminar $codigo }

# #7 revisión de accesibilidad
Escribir '3/3 - Pruebas e2e y accesibilidad (npm run e2e)...'

$proceso = $null
try {
    $salidaBackend = Join-Path $backend 'target\backend-pruebas.out'
    $salidaError = Join-Path $backend 'target\backend-pruebas.err'
    $proceso = Start-Process -FilePath (Join-Path $backend 'mvnw.cmd') `
        -ArgumentList '-q', 'spring-boot:run' `
        -WorkingDirectory $backend `
        -RedirectStandardOutput $salidaBackend `
        -RedirectStandardError $salidaError `
        -PassThru -WindowStyle Hidden

    $listo = $false
    for ($intento = 0; $intento -lt 90; $intento++) {
        Start-Sleep -Seconds 2
        if ($proceso.HasExited) { break }
        try {
            $salud = Invoke-WebRequest -UseBasicParsing 'http://localhost:8080/actuator/health' -TimeoutSec 3
            if ($salud.StatusCode -eq 200) { $listo = $true; break }
        } catch {
        }
    }
    if (-not $listo) {
        Escribir 'El backend no respondio en el puerto 8080.'
        Get-Content $salidaBackend -Tail 30 -ErrorAction SilentlyContinue
        Terminar 1
    }
    Escribir 'Backend listo en el puerto 8080.'

    Push-Location $frontend
    npm run e2e 2>&1 | Tee-Object -FilePath $log -Append | Select-Object -Last 40
    $codigo = $LASTEXITCODE
    Pop-Location
    if ($codigo -ne 0) { Terminar $codigo }
}
finally {
    if ($proceso -and -not $proceso.HasExited) {
        Escribir 'Deteniendo el backend...'
        & taskkill.exe /PID $proceso.Id /T /F | Out-Null
    }
}

Terminar 0
