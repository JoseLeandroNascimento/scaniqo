$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
Add-Type -AssemblyName System.Drawing
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem

$promoRoot = Split-Path -Parent $PSScriptRoot
$locales = @('pt-BR', 'en-US')
$slides = @('01-library', '02-filters', '03-fill', '04-signature', '05-tools')
$files = @()

# Keep an unadorned tablet set for Google Play, without changing UI geometry.
foreach ($locale in $locales) {
    $cleanFolder = Join-Path $promoRoot "$locale/tablet-clean"
    New-Item -ItemType Directory -Path $cleanFolder -Force | Out-Null
    foreach ($slide in $slides) {
        $raw = Join-Path $PSScriptRoot "screens/tablet/$locale/$slide.png"
        if (!(Test-Path -LiteralPath $raw)) { throw "Missing capture: $raw" }
        $clean = Join-Path $cleanFolder "$slide.png"
        Copy-Item -LiteralPath $raw -Destination $clean -Force
        & (Join-Path $PSScriptRoot 'convert-rgb.ps1') -ImagePath $clean
    }
}

foreach ($locale in $locales) {
    foreach ($device in @('phone', 'tablet', 'tablet-clean')) {
        foreach ($slide in $slides) {
            $relative = "$locale/$device/$slide.png"
            $path = Join-Path $promoRoot $relative
            if (!(Test-Path -LiteralPath $path)) { throw "Missing output: $relative" }
            $bytes = [System.IO.File]::ReadAllBytes($path)
            if ($bytes.Length -gt (8 * 1024 * 1024)) { throw "Over 8 MB: $relative" }
            if ($bytes[24] -ne 8 -or $bytes[25] -ne 2) { throw "Not RGB24: $relative" }
            $bitmap = [System.Drawing.Image]::FromFile($path)
            try {
                $expectedWidth = if ($device -eq 'phone') { 1080 } else { 1920 }
                $expectedHeight = if ($device -eq 'phone') { 1920 } else { 1080 }
                if ($bitmap.Width -ne $expectedWidth -or $bitmap.Height -ne $expectedHeight) {
                    throw "Unexpected dimensions: $relative"
                }
                $files += [pscustomobject]@{
                    path = $relative
                    width = $bitmap.Width
                    height = $bitmap.Height
                    bytes = $bytes.Length
                    sha256 = (Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash.ToLowerInvariant()
                }
            } finally { $bitmap.Dispose() }
        }
    }
}
if ($files.Count -ne 30) { throw "Expected 30 PNGs; found $($files.Count)." }

$manifest = [pscustomobject]@{
    count = $files.Count
    format = 'PNG RGB24'
    maxBytes = ($files | Measure-Object -Property bytes -Maximum).Maximum
    files = $files
}
$manifest | ConvertTo-Json -Depth 5 | Set-Content -LiteralPath (Join-Path $PSScriptRoot 'validation.json') -Encoding UTF8

$zipPath = Join-Path $promoRoot 'scaniqo-promotional-pt-en.zip'
$tempZip = Join-Path $promoRoot 'scaniqo-promotional-pt-en.tmp.zip'
if (Test-Path -LiteralPath $tempZip) { Remove-Item -LiteralPath $tempZip }
$archive = [System.IO.Compression.ZipFile]::Open($tempZip, [System.IO.Compression.ZipArchiveMode]::Create)
try {
    foreach ($file in $files) {
        [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
            $archive, (Join-Path $promoRoot $file.path), $file.path,
            [System.IO.Compression.CompressionLevel]::Optimal) | Out-Null
    }
    [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
        $archive, (Join-Path $promoRoot 'upload-guide.txt'), 'upload-guide.txt',
        [System.IO.Compression.CompressionLevel]::Optimal) | Out-Null

    # The extracted gallery already contains the package, so replace its ZIP link with the guide.
    $gallery = [System.IO.File]::ReadAllText((Join-Path $promoRoot 'index.html'))
    $gallery = $gallery.Replace(
        '<a class="zip" href="scaniqo-promotional-pt-en.zip" download>Baixar pacote ZIP</a>',
        '<a class="zip" href="upload-guide.txt">Guia de envio</a>')
    $entry = $archive.CreateEntry('index.html')
    $writer = [System.IO.StreamWriter]::new($entry.Open(), [System.Text.UTF8Encoding]::new($false))
    try { $writer.Write($gallery) } finally { $writer.Dispose() }
} finally { $archive.Dispose() }

$check = [System.IO.Compression.ZipFile]::OpenRead($tempZip)
try {
    if ($check.Entries.Count -ne 32) { throw "Expected 32 ZIP entries; found $($check.Entries.Count)." }
    foreach ($file in $files) {
        $entry = $check.GetEntry($file.path)
        if (!$entry -or $entry.Length -ne $file.bytes) { throw "Invalid ZIP entry: $($file.path)" }
    }
} finally { $check.Dispose() }
Move-Item -LiteralPath $tempZip -Destination $zipPath -Force
[pscustomobject]@{
    images = $files.Count
    largestPngKB = [math]::Round($manifest.maxBytes / 1024)
    zipMB = [math]::Round((Get-Item -LiteralPath $zipPath).Length / 1MB, 2)
    archive = $zipPath
} | ConvertTo-Json
