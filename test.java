# ==========================================================================
#  ACTUALIZAR-BASEII-27  -  Acumulativo: incluye el 25 y el 26 (no hace falta
#  aplicarlos por separado; si ya aplicaste alguno, no pasa nada).
#  REQUIERE el parche 24.
#   - 25: DataCenter sigue sola despues de "Ejecutar tarea", "Reprocesar" o
#         "Generar reversa" (antes habia que pulsar "Actualizar" una vez).
#   - 26: AppSecurity por http (sistema interno): en appsettings.json
#         "AppSecurity": { ..., "PermitirHttp": true }   (por defecto false).
#         Fuera de Development, sin esa opcion la app exige https y no
#         arranca (500.30). Con true arranca y deja una advertencia en el
#         Visor de eventos en cada inicio.
#
#  Guardalo como actualizar-baseii-27.txt DENTRO de la carpeta BaseII.Web
#  (la del .csproj) o en la que la contiene, y ejecuta en cmd desde ahi:
#
#  powershell -NoProfile -ExecutionPolicy Bypass -Command "Get-Content .\actualizar-baseii-27.txt -Raw | Invoke-Expression"
#
#  Cambia solo los fragmentos necesarios de cada archivo (no reemplaza
#  archivos completos). Si un fragmento no se encuentra, lo dice y NO cambia
#  nada. Copias de seguridad: *.antes-27
# ==========================================================================
function Principal {
$ErrorActionPreference = 'Stop'
$Proyecto = 'BaseII.Web'
$aqui = (Get-Location).Path
$dir = $null
foreach ($c in @($aqui, (Join-Path $aqui $Proyecto), (Join-Path (Join-Path $aqui $Proyecto) $Proyecto))) {
    if (Test-Path (Join-Path $c "$Proyecto.csproj")) { $dir = $c; break }
}
if (-not $dir) { Write-Host '  [ERROR] No encontre BaseII.Web.csproj aqui. Guarda el archivo en la carpeta del proyecto.' -ForegroundColor Red; return }
Write-Host "  Proyecto: $dir" -ForegroundColor Cyan

$sha = [Security.Cryptography.SHA256]::Create()
function Huella([byte[]]$b) { return [BitConverter]::ToString($sha.ComputeHash($b)).Replace('-', '') }
function Abrir([string]$b64, [string]$h) {
    $bytes = [Convert]::FromBase64String($b64)
    $ms = New-Object IO.MemoryStream(,$bytes)
    $gz = New-Object IO.Compression.GZipStream($ms, [IO.Compression.CompressionMode]::Decompress)
    $out = New-Object IO.MemoryStream
    $gz.CopyTo($out); $gz.Dispose()
    $datos = $out.ToArray()
    if ((Huella $datos) -ne $h) { throw "El contenido no coincide con su huella (pegado incompleto o modificado)." }
    return (New-Object Text.UTF8Encoding($false)).GetString($datos)
}
function TieneBom([string]$ruta) {
    $b = [IO.File]::ReadAllBytes($ruta)
    return ($b.Length -ge 3 -and $b[0] -eq 0xEF -and $b[1] -eq 0xBB -and $b[2] -eq 0xBF)
}
function Leer([string]$ruta) { return [IO.File]::ReadAllText($ruta, [Text.Encoding]::UTF8) }
function FinDeLinea([string]$t) { if ($t.Contains("`r`n")) { return "`r`n" } else { return "`n" } }
# Texto comparable: sin BOM, saltos LF y sin espacios al final de cada linea.
function Normal([string]$t) {
    $t = $t.TrimStart([char]0xFEFF) -replace "`r`n", "`n"
    return ((($t -split "`n") | ForEach-Object { $_.TrimEnd() }) -join "`n")
}
function Cuenta([string]$texto, [string]$buscar) {
    return ([regex]::Matches($texto, [regex]::Escape($buscar))).Count
}

try {
    if ((Leer (Join-Path $dir 'wwwroot\js\site.js')).IndexOf('iniciarBuscadoresTablas') -lt 0) {
        throw "Este parche requiere el 24 (buscador de tablas). Aplique primero actualizar-baseii-24."
    }
    $datos = (Abrir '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') | ConvertFrom-Json

    # 1) Cambios por fragmento, en memoria. Nada se escribe hasta el final.
    $archivos = [ordered]@{}
    $yaEstaban = 0; $aplicados = 0
    foreach ($e in $datos.edits) {
        $rel = $e.path.Replace('/', '\')
        $ruta = Join-Path $dir $rel
        if (-not $archivos.Contains($rel)) {
            if (-not (Test-Path $ruta)) { throw "Falta el archivo $rel" }
            $orig = Leer $ruta
            $archivos[$rel] = @{ Ruta = $ruta; Fin = (FinDeLinea $orig); Bom = (TieneBom $ruta); Texto = (Normal $orig); Cambio = $false }
        }
        $a = $archivos[$rel]
        $viejo = Normal $e.old
        $nuevo = Normal $e.new
        if ($a.Texto.Contains($nuevo)) { $yaEstaban++; continue }
        $n = Cuenta $a.Texto $viejo
        if ($n -ne 1) {
            $linea = ($viejo -split "`n")[0].Trim()
            throw "En $rel no encontre (o hay $n veces) el fragmento que empieza con: $linea"
        }
        $a.Texto = $a.Texto.Replace($viejo, $nuevo)
        $a.Cambio = $true
        $aplicados++
    }

    # 2) Archivos nuevos (completos).
    $nuevos = @()
    foreach ($f in $datos.nuevos) {
        $rel = $f.path.Replace('/', '\')
        $ruta = Join-Path $dir $rel
        $contenido = Normal $f.content
        if ((Test-Path $ruta) -and ((Normal (Leer $ruta)) -eq $contenido)) { $yaEstaban++; continue }
        $nuevos += ,@($ruta, $contenido, $rel)
    }

    # 3) Todo listo: recien ahora se escribe (copia .antes-27 de lo que cambia).
    $utf8 = New-Object Text.UTF8Encoding($false)
    $utf8Bom = New-Object Text.UTF8Encoding($true)
    foreach ($rel in $archivos.Keys) {
        $a = $archivos[$rel]
        if (-not $a.Cambio) { Write-Host ("  [=]     " + $rel + ' (ya actualizado)') -ForegroundColor DarkGray; continue }
        if (-not (Test-Path ($a.Ruta + '.antes-27'))) { Copy-Item $a.Ruta ($a.Ruta + '.antes-27') }
        $texto = $a.Texto -replace "`n", $a.Fin
        if ($a.Bom) { [IO.File]::WriteAllText($a.Ruta, $texto, $utf8Bom) } else { [IO.File]::WriteAllText($a.Ruta, $texto, $utf8) }
        Write-Host ('  [OK]    ' + $rel) -ForegroundColor Green
    }
    foreach ($n in $nuevos) {
        $carpeta = Split-Path $n[0] -Parent
        if (-not (Test-Path $carpeta)) { $null = New-Item -ItemType Directory -Path $carpeta }
        if (Test-Path $n[0]) { if (-not (Test-Path ($n[0] + '.antes-27'))) { Copy-Item $n[0] ($n[0] + '.antes-27') } }
        [IO.File]::WriteAllText($n[0], ($n[1] -replace "`n", "`r`n"), $utf8Bom)
        Write-Host ('  [OK]    ' + $n[2] + ' (nuevo)') -ForegroundColor Green
    }
    Write-Host ("          Cambios aplicados: $aplicados. Ya estaban: $yaEstaban.") -ForegroundColor DarkGray
    Write-Host ''
    Write-Host 'AppSecurity por http (sistema interno): en el appsettings.json del SERVIDOR' -ForegroundColor Yellow
    Write-Host '  agregue  "PermitirHttp": true  dentro de la seccion "AppSecurity".' -ForegroundColor Yellow
    Write-Host 'LISTO. En Visual Studio: Shift+F5 y luego F5 (probar), y despues Publicar.' -ForegroundColor Cyan
    Write-Host '(Las copias *.antes-27 se pueden borrar cuando todo funcione.)'
} catch {
    Write-Host ("  [ERROR] " + $_.Exception.Message) -ForegroundColor Red
    Write-Host '  No se cambio ningun archivo.' -ForegroundColor Red
}
}
Principal
