# Downloads the home-page hero photos (Wikimedia Commons) into backend\src\main\resources\static\img\hero
# so the site serves them locally instead of hotlinking. Run from the project root:
#   powershell -ExecutionPolicy Bypass -File .\scripts\download-hero-photos.ps1
$ErrorActionPreference = 'Stop'
$dest = Join-Path $PSScriptRoot '..\backend\src\main\resources\static\img\hero'
New-Item -ItemType Directory -Force -Path $dest | Out-Null
$files = @(
 'Vidhan_Souda_Karnataka.jpg',
 'Glasshouse_and_fountain_at_lalbagh.jpg',
 'Bangalore_Palace.jpg',
 'Mysore_Palace_Morning.jpg',
 'Brindavan_Gardens.JPG',
 'Hampi_virupaksha_temple.jpg',
 'Jog_Falls_05092016.jpg',
 'NW_Ghats_Central_Harangi_Reservoir_Apr24_A7C_10575.jpg',
 'Bhagamandala_Birdseye_View_Coorg_Feb24_A7C_09524.jpg',
 'Shola_Grasslands_and_forests_in_the_Kudremukh_National_Park,_Western_Ghats,_Karnataka.jpg'
)
foreach ($f in $files) {
  $url = 'https://commons.wikimedia.org/wiki/Special:FilePath/' + [uri]::EscapeDataString($f) + '?width=1920'
  $out = Join-Path $dest $f
  try {
    Invoke-WebRequest -Uri $url -OutFile $out -UserAgent 'AquaSenseCity/1.0 (local project setup)' -MaximumRedirection 5
    Write-Host "OK   $f"
  } catch { Write-Warning "FAIL $f : $($_.Exception.Message)" }
}
Write-Host "Done. Photos are in $dest"
