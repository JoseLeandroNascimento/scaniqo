param([Parameter(Mandatory = $true)][string]$ImagePath)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$resolvedPath = [System.IO.Path]::GetFullPath($ImagePath)
$temporaryPath = $resolvedPath + '.rgb.png'
$sourceImage = [System.Drawing.Image]::FromFile($resolvedPath)
$rgbImage = $null
$graphics = $null
try {
    $rgbImage = [System.Drawing.Bitmap]::new(
        $sourceImage.Width,
        $sourceImage.Height,
        [System.Drawing.Imaging.PixelFormat]::Format24bppRgb
    )
    $graphics = [System.Drawing.Graphics]::FromImage($rgbImage)
    $graphics.Clear([System.Drawing.Color]::White)
    $graphics.DrawImageUnscaled($sourceImage, 0, 0)
    $rgbImage.Save($temporaryPath, [System.Drawing.Imaging.ImageFormat]::Png)
}
finally {
    if ($graphics) { $graphics.Dispose() }
    if ($rgbImage) { $rgbImage.Dispose() }
    $sourceImage.Dispose()
}
Move-Item -LiteralPath $temporaryPath -Destination $resolvedPath -Force
