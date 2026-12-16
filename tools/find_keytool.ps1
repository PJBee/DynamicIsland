# بيدوّر على keytool.exe في أي JDK على الجهاز ويطبع مساره
$ErrorActionPreference = 'SilentlyContinue'

$c = Get-Command keytool
if ($c) { $c.Source; exit }

if ($env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME\bin\keytool.exe")) { "$env:JAVA_HOME\bin\keytool.exe"; exit }

# نسأل java نفسه هو متسطّب فين (java.home)
if (Get-Command java) {
    $jh = (& java -XshowSettings:properties -version 2>&1 | Select-String 'java.home' | Select-Object -First 1) -replace '.*java\.home\s*=\s*', ''
    $jh = "$jh".Trim()
    if ($jh -and (Test-Path "$jh\bin\keytool.exe")) { "$jh\bin\keytool.exe"; exit }
}

# دوّر في الأماكن المعتادة (Android Studio JBR، Oracle، Adoptium، ...)
$roots = @(
    "$env:ProgramFiles\Android",
    "$env:ProgramFiles\Java",
    "$env:ProgramFiles\Eclipse Adoptium",
    "$env:ProgramFiles\Microsoft",
    "$env:ProgramFiles\Zulu",
    "$env:LOCALAPPDATA\Programs",
    "$env:USERPROFILE\.jdks"
) | Where-Object { Test-Path $_ }
$f = Get-ChildItem $roots -Recurse -Filter keytool.exe | Select-Object -First 1
if ($f) { $f.FullName }
