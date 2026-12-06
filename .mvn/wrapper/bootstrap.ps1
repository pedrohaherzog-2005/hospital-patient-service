$ErrorActionPreference = 'Stop'
$root = Join-Path $env:USERPROFILE '.m2\hospital-maven'
$exe = Join-Path $root 'apache-maven-3.9.9\bin\mvn.cmd'
if (Test-Path $exe) { exit 0 }
New-Item -ItemType Directory -Force $root | Out-Null
$url = 'https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.9/apache-maven-3.9.9-bin.zip'
$zip = Join-Path $root 'maven.zip'
Invoke-WebRequest -UseBasicParsing $url -OutFile $zip
$expected = (Invoke-WebRequest -UseBasicParsing "$url.sha512").Content.Trim().Split(' ')[0]
if ((Get-FileHash $zip -Algorithm SHA512).Hash -ne $expected) { Remove-Item $zip; throw 'Checksum invalido' }
Expand-Archive $zip -DestinationPath $root -Force
Remove-Item $zip
