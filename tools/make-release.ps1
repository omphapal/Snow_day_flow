$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot; Set-Location -LiteralPath $root
Remove-Item release\*.zip -ErrorAction SilentlyContinue
Compress-Archive -LiteralPath 'dist\DAYFLOW' -DestinationPath 'release\DAYFLOW-windows-x64-portable.zip'
# Source only: no build output, and no screenshots of a personal desktop.
$stage=Join-Path $env:TEMP ('dayflow-src-'+[guid]::NewGuid()); $dst=Join-Path $stage 'DAYFLOW'
robocopy $root $dst /E /NFL /NDL /NJH /NJS /XD build dist release release-input target bin obj publish evidence .git | Out-Null
Compress-Archive -LiteralPath $dst -DestinationPath 'release\DAYFLOW-source.zip'
Remove-Item -LiteralPath $stage -Recurse -Force
Copy-Item docs\TEST_REPORT.md,docs\CHANGELOG.md release -Force; Move-Item release\CHANGELOG.md release\RELEASE_NOTES.md -Force
Get-ChildItem release -File | Where-Object Extension -in '.zip','.exe' | ForEach-Object {(Get-FileHash -LiteralPath $_.FullName).Hash.ToLower()+'  '+$_.Name} | Set-Content release\SHA256SUMS.txt -Encoding ascii
