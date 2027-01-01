param([switch]$TestOnly)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
function Invoke-Step([string]$Tool, [string[]]$Arguments) {
  & $Tool @Arguments
  if ($LASTEXITCODE -ne 0) {throw "$Tool failed with code $LASTEXITCODE"}
}
$build=Join-Path $PSScriptRoot ('build/'+[guid]::NewGuid().ToString('N'))
$lib=Join-Path $build 'app'
$classes=Join-Path $build 'classes'
New-Item $lib,$classes -ItemType Directory -Force | Out-Null
if($env:STAR_JSON){Copy-Item -LiteralPath $env:STAR_JSON -Destination "$lib/json.jar"}
else{Invoke-WebRequest -Uri 'https://repo.maven.apache.org/maven2/org/json/json/20250517/json-20250517.jar' -OutFile "$lib/json.jar"}
if ((Get-FileHash "$lib/json.jar").Hash -ne '3EA61B2A06E31EDF1C91134FE9106B0EBB16628BE169F3DB75BC7A2B06B45796'){throw 'Invalid org.json download'}
Invoke-Step javac @('-encoding','UTF-8','-d',$classes,'-cp',"$lib/json.jar",'Profiles.java','Packs.java','Desktop.java','Game.java','Microsoft.java','SelfTest.java')
Copy-Item 'releases.json' -Destination $classes
Invoke-Step java @('-cp',"$classes;$lib/json.jar",'-ea','star.SelfTest',"$build/test")
if($TestOnly){return}
Copy-Item -LiteralPath 'index.html','sky.png','style.css','app.js','studio.js','icon.png' -Destination $classes
Invoke-Step jar @('cf',"$lib/star.jar",'-C',$classes,'.')
Invoke-Step "$env:WINDIR/Microsoft.NET/Framework64/v4.0.30319/csc.exe" @('/nologo','/target:winexe','/platform:x64','/optimize+','/codepage:65001','/out:STAR LAUNCHER.exe','/win32icon:icon.ico','/reference:System.IO.Compression.FileSystem.dll',"/resource:$lib/star.jar,star.jar","/resource:$lib/json.jar,json.jar",'Star.cs')
Compress-Archive -LiteralPath 'STAR LAUNCHER.exe','README.md','LICENSE' -DestinationPath 'STAR-Windows.zip' -Force
