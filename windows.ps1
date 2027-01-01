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
Invoke-Step javac @('-encoding','UTF-8','-d',$classes,'-cp',"$lib/json.jar",'Profiles.java','Packs.java','Desktop.java','SelfTest.java')
Invoke-Step java @('-cp',"$classes;$lib/json.jar",'-ea','star.SelfTest',"$build/test")
if($TestOnly){return}
Copy-Item -LiteralPath 'index.html','sky.png','style.css','app.js','icon.png' -Destination $classes
Invoke-Step jar @('cf',"$lib/star.jar",'-C',$classes,'.')
Invoke-Step jlink @('--add-modules','java.base,java.desktop,jdk.httpserver,jdk.crypto.ec,jdk.localedata','--include-locales=en,ru','--strip-debug','--no-header-files','--no-man-pages','--compress=zip-9','--output',"$build/jre")
Invoke-Step jpackage @('--type','app-image','--name','STAR LAUNCHER','--app-version','1.0.0','--dest',$build,'--input',$lib,'--main-jar','star.jar','--main-class','star.Desktop','--icon','icon.ico','--runtime-image',"$build/jre")
if(!(Test-Path "$build/STAR LAUNCHER/runtime/bin/keytool.exe")){throw 'Missing keytool'}
Copy-Item LICENSE,README.md -Destination "$build/STAR LAUNCHER"
Compress-Archive -LiteralPath "$build/STAR LAUNCHER" -DestinationPath 'STAR-Windows.zip' -Force
Write-Output "Windows package: $build"
