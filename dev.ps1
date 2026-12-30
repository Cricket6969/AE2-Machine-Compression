$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$jdk = Get-ChildItem "$HOME\.gradle\jdks" -Directory -Filter 'eclipse*21-*' -ErrorAction SilentlyContinue | Select-Object -First 1
if ($jdk) { $env:JAVA_HOME = $jdk.FullName }

function Get-ModDependency($file, $url, $hash) {
    if (!(Test-Path $file)) {
        New-Item -ItemType Directory -Force libs | Out-Null
        Invoke-WebRequest -UseBasicParsing $url -OutFile $file
    }
    if ((Get-FileHash $file).Hash -ne $hash) { throw "Unexpected checksum for $file" }
}

if (!(Test-Path '../Original_Mods/appliedenergistics2-19.2.20.jar')) {
    Get-ModDependency libs/appliedenergistics2-19.2.20.jar 'https://cdn.modrinth.com/data/XxWD5pD3/versions/7Ac6mXbf/appliedenergistics2-19.2.20.jar' '219CBF2B3E677567D843DDEEA568EDA75DB35DEA545B04B7B904C8587C264077'
}

Get-ModDependency libs/guideme.jar 'https://cdn.modrinth.com/data/Ck4E7v7R/versions/QeYKsstN/guideme-21.1.22.jar' '108337FF98C706B18ED2FBEC077B3337BA72C08F8B46A273534886280E89EF0D'
Get-ModDependency libs/jei.jar 'https://cdn.modrinth.com/data/u6dRKJwZ/versions/Eynzc0hl/jei-1.21.1-neoforge-19.76.1.484.jar' '792672A26E6F301916D2E234CA90311A3D9BC4CA2681FB2E4B967B07A97F0554'

Get-ModDependency libs/mezz_config.jar 'https://cdn.modrinth.com/data/7tEfOcA7/versions/SRjy4ICI/mezz_config-1.21.1-neoforge-0.7.6-standalone.jar' 'F84CC83E968E7B7AFD024EFF0D2281249A81C0D7940554F3499188648F92D5B5'

$atm = $args -contains '-Patm'
if ($atm) {
    if (!(Test-Path '../Original_Mods/allthemodium-3.2.1_mc_1.21.1.jar') -and !(Test-Path 'libs/allthemodium-3.2.1_mc_1.21.1.jar')) {
        throw 'For -Patm place allthemodium-3.2.1_mc_1.21.1.jar in libs/.'
    }
    Get-ModDependency libs/geckolib.jar 'https://cdn.modrinth.com/data/8BmcQJ2H/versions/k7D9pAsm/geckolib-neoforge-1.21.1-4.9.6.jar' 'F1D8BB6BEB736D566E1EF5F9CF53FFE32D820668C79CA4599C856C61F4AED9EE'
}
$packTest = $args -contains '-PpackTest'
if ($packTest) {
    if (!$atm -or $args -notcontains 'runGameTestServer') { throw 'Use runGameTestServer -Patm -PpackTest' }
    Get-ModDependency libs/kubejs.jar 'https://cdn.modrinth.com/data/umyGl7zF/versions/GDXCpKlp/kubejs-neoforge-2101.7.2-build.381.jar' '07D8CB7AC1F7EF81F17AE00BFD84C92C18AC0398E83E64A27D91717969316BC0'
    Get-ModDependency libs/rhino.jar 'https://cdn.modrinth.com/data/sk9knFPE/versions/SqkDvOLG/rhino-2101.2.8-build.91.jar' '1D53D962AA4DAC54BCBB4F998C1845980CF194318F1D6B1580EA6AC15CCE5EF3'
    Get-ModDependency libs/better-advanced-tooltips.jar 'https://cdn.modrinth.com/data/iHLDc0eo/versions/uPFbnD32/better-advanced-tooltips-2101.1.0-build.5.jar' '0F76D46F2F18EB67E67C7974170D7B27DEB66473396461C8DC50D6949DE1449B'
    New-Item -ItemType Directory -Force build/packTestRun/config,build/packTestRun/kubejs/server_scripts | Out-Null
    Copy-Item src/packtest/fixtures/balance.toml build/packTestRun/config/ae2compression-common.toml -Force
    Copy-Item src/packtest/fixtures/machines.js build/packTestRun/kubejs/server_scripts -Force
}
$panels = $args -contains '-Ppanels'
if ($panels) {
    if (!$atm -or $args -notcontains 'smokeClient' -or $args -notcontains '-Pjei') { throw 'Use smokeClient -Pjei -Patm -Ppanels' }
    New-Item -ItemType Directory -Force build/panelRun/config | Out-Null
    Copy-Item src/smoke/panels.toml build/panelRun/config/ae2compression-common.toml -Force
}
$verifyJar = $args -like '-PverifyJar=*'
$legacy = $args -contains '-PwriteLegacy'
# Keep each profile's output, world and log independent of the last suite run.
if ($args -contains 'runGameTestServer') {
    $compat = $args -contains '-Pcompat'
    $run = if ($verifyJar) {
        if ($legacy) { 'legacyRun' } elseif ($compat) { 'compatJarRun' } else { 'verificationRun' }
    } elseif ($compat) { 'compatRun' } elseif ($packTest) { 'packTestRun' }
      elseif ($atm) { 'atmGameTestRun' } else { 'gameTestRun' }
    if ($verifyJar) {
        # The disposable server can retain its replacement recipe between runs.
        $fixture = "build/$run/world/datapacks/compression-reload-test/data/compressionchecks/recipe/reload.json"
        if (Test-Path -LiteralPath $fixture -PathType Leaf) {
            Copy-Item -LiteralPath src/verification/resources/data/compressionchecks/recipe/reload.json -Destination $fixture -Force
        }
    }
}
$start = Get-Date
if (!$args.Count) { $args = @('build') }
# Different source sets need separate task histories, even during concurrent headless checks.
$profile = if ($args -contains 'runGameTestServer') { 'server-tests' }
           elseif ($args -contains 'smokeClient' -or $args -contains 'checkSmoke') { 'client-tests' }
           else { 'production' }
& .\gradlew.bat --project-cache-dir ".gradle/$profile" @args
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
if ($args -contains 'runGameTestServer') {
    $log = Get-Item "build/$run/logs/latest.log"
    $suite = if ($verifyJar) { 'verification' } elseif ($packTest) { 'packtest' } else { 'gametest' }
    $package = if ($verifyJar) { 'compressionchecks' } else { 'ae2compression' }
    $count = (Select-String -Path "src/$suite/java/dev/$package/*Tests.java" -Pattern '@GameTest\(').Count
    if (!$count -or $log.LastWriteTime -lt $start -or !(Select-String -Path $log.FullName -SimpleMatch "All $count required tests passed" -Quiet)) {
        throw 'Minecraft did not report the expected number of passed tests.'
    }
}
if ($args -contains 'smokeClient') {
    $log = if ($panels) { Get-Item build/panelRun/logs/latest.log } elseif ($atm) { Get-Item build/atmSmokeRun/logs/latest.log } else { Get-Item build/smokeRun/logs/latest.log }
    if ($log.LastWriteTime -lt $start -or !(Select-String -Path $log.FullName -SimpleMatch 'AE2 Compression client checks passed' -Quiet)) {
        throw 'Minecraft did not confirm the client smoke checks.'
    }
}
exit $LASTEXITCODE
