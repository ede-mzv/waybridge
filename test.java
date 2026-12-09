# ==========================================================================
#  ACTUALIZAR-BASEII-28  -  Clave del usuario SQL CIFRADA en un archivo
#  (temporal, hasta tener Vault). No depende de otros parches.
#
#  Que agrega:
#   - Infraestructura\SecretosBaseDatos.cs (nuevo) y 2 cambios en Program.cs.
#   - Si en appsettings.json existe  "SecretosBaseDatos": { "Archivo": "..." }
#     la app lee ese archivo (servidor, usuario, bases y ClaveCifrada),
#     descifra la clave SOLO EN MEMORIA y arma las cadenas de conexion.
#     Si no existe esa opcion, todo sigue igual que antes.
#   - Comandos en el servidor (cmd como administrador, en la carpeta de la app):
#       dotnet BaseII.Web.dll --baseii=cifrar-clave
#       dotnet BaseII.Web.dll --baseii=verificar-secretos
#
#  Guardalo como actualizar-baseii-28.txt DENTRO de la carpeta BaseII.Web
#  (la del .csproj) o en la que la contiene, y ejecuta en cmd desde ahi:
#
#  powershell -NoProfile -ExecutionPolicy Bypass -Command "Get-Content .\actualizar-baseii-28.txt -Raw | Invoke-Expression"
#
#  Cambia solo fragmentos. Si uno no se encuentra, lo dice y NO cambia nada.
#  Copias de seguridad: *.antes-28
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
    $datos = (Abrir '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' 'F1AB884A2EF86231FEB58D6494F666CBE7E670FE20479315B6DE836929EA94CB') | ConvertFrom-Json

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

    # 3) Todo listo: recien ahora se escribe (copia .antes-28 de lo que cambia).
    $utf8 = New-Object Text.UTF8Encoding($false)
    $utf8Bom = New-Object Text.UTF8Encoding($true)
    foreach ($rel in $archivos.Keys) {
        $a = $archivos[$rel]
        if (-not $a.Cambio) { Write-Host ("  [=]     " + $rel + ' (ya actualizado)') -ForegroundColor DarkGray; continue }
        if (-not (Test-Path ($a.Ruta + '.antes-28'))) { Copy-Item $a.Ruta ($a.Ruta + '.antes-28') }
        $texto = $a.Texto -replace "`n", $a.Fin
        if ($a.Bom) { [IO.File]::WriteAllText($a.Ruta, $texto, $utf8Bom) } else { [IO.File]::WriteAllText($a.Ruta, $texto, $utf8) }
        Write-Host ('  [OK]    ' + $rel) -ForegroundColor Green
    }
    foreach ($n in $nuevos) {
        $carpeta = Split-Path $n[0] -Parent
        if (-not (Test-Path $carpeta)) { $null = New-Item -ItemType Directory -Path $carpeta }
        if (Test-Path $n[0]) { if (-not (Test-Path ($n[0] + '.antes-28'))) { Copy-Item $n[0] ($n[0] + '.antes-28') } }
        [IO.File]::WriteAllText($n[0], ($n[1] -replace "`n", "`r`n"), $utf8Bom)
        Write-Host ('  [OK]    ' + $n[2] + ' (nuevo)') -ForegroundColor Green
    }
    Write-Host ("          Cambios aplicados: $aplicados. Ya estaban: $yaEstaban.") -ForegroundColor DarkGray
    Write-Host ''
    Write-Host 'Para usarlo en el servidor: ver los pasos al final del mensaje de Claude (archivo de secretos y --baseii=cifrar-clave).' -ForegroundColor Yellow
    Write-Host 'LISTO. En Visual Studio: Shift+F5 y luego F5 (probar), y despues Publicar.' -ForegroundColor Cyan
    Write-Host '(Las copias *.antes-28 se pueden borrar cuando todo funcione.)'
} catch {
    Write-Host ("  [ERROR] " + $_.Exception.Message) -ForegroundColor Red
    Write-Host '  No se cambio ningun archivo.' -ForegroundColor Red
}
}
Principal
