# =====================================================================
# CineBox - Conecta la aplicación a la base MySQL de Clever Cloud.
#
# Pide los datos de conexión del complemento MySQL (pestaña "Information"
# en la consola de Clever Cloud). La contraseña se escribe oculta y solo
# vive en esta ventana de PowerShell: no se guarda en ningún archivo.
#
# Uso, desde la carpeta CineBox:
#   .\conectar_clever.ps1               # arranca la app contra Clever Cloud
#   .\conectar_clever.ps1 -CargarDatos  # además recrea las tablas y carga los datos de prueba
#
# Si Windows no deja ejecutar el script:
#   powershell -ExecutionPolicy Bypass -File .\conectar_clever.ps1 -CargarDatos
# =====================================================================
param(
    [switch]$CargarDatos,
    [string]$HostBd,
    [string]$Puerto,
    [string]$NombreBd,
    [string]$Usuario
)

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

Write-Host ""
Write-Host "Datos del complemento MySQL de Clever Cloud (pestaña Information):" -ForegroundColor Cyan
if (-not $HostBd)   { $HostBd = Read-Host "Host" }
if (-not $Puerto)   { $Puerto = Read-Host "Port (Enter = 3306)" }
if ([string]::IsNullOrWhiteSpace($Puerto)) { $Puerto = "3306" }
if (-not $NombreBd) { $NombreBd = Read-Host "Database name" }
if (-not $Usuario)  { $Usuario = Read-Host "User" }
Write-Host "Host: $HostBd  |  Puerto: $Puerto  |  Base: $NombreBd  |  Usuario: $Usuario"
$claveSegura = Read-Host "Pega la contraseña (Password) y presiona Enter; no se verá al escribir" -AsSecureString
$hostBd = $HostBd; $puerto = $Puerto; $nombreBd = $NombreBd; $usuario = $Usuario
$clave = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
    [Runtime.InteropServices.Marshal]::SecureStringToBSTR($claveSegura))

$env:MYSQL_ADDON_HOST = $hostBd.Trim()
$env:MYSQL_ADDON_PORT = $puerto.Trim()
$env:MYSQL_ADDON_DB = $nombreBd.Trim()
$env:MYSQL_ADDON_USER = $usuario.Trim()
$env:MYSQL_ADDON_PASSWORD = $clave

if ($CargarDatos) {
    # Se usa Python (PyMySQL) porque el cliente mysql de XAMPP no soporta el
    # método de autenticación caching_sha2_password de MySQL 8.4.
    # El script revisa si hay tablas con los mismos nombres y pide confirmación antes de borrarlas.
    python sql\cargar_en_clever.py
    if ($LASTEXITCODE -ne 0) {
        Write-Host "No se cargaron los datos. Revisa el mensaje de arriba." -ForegroundColor Red
        exit 1
    }
}

# Libera conexiones viejas que hayan quedado abiertas en Clever Cloud (el plan DEV admite pocas)
python sql\liberar_conexiones.py
if ($LASTEXITCODE -ne 0) {
    Write-Host "No se pudo conectar a Clever Cloud. Revisa la contraseña." -ForegroundColor Red
    exit 1
}
if (-not $env:JAVA_HOME) {
    $env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-17.0.17.10-hotspot"
}
Write-Host "Arrancando CineBox contra Clever Cloud en http://localhost:8080 (Ctrl+C para detener)..." -ForegroundColor Cyan
.\mvnw.cmd spring-boot:run
