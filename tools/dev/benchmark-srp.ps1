param(
    [Parameter(Mandatory)][string]$SrpJar,
    [ValidateRange(1, 20)][int]$Runs = 3
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path "$PSScriptRoot/../..").Path
$jar = Get-Item -LiteralPath $SrpJar
$script = (Get-Content "$PSScriptRoot/server-scripts/lib.js" -Raw) + "`n" +
    (Get-Content "$PSScriptRoot/server-scripts/scenarios/srp-benchmark.js" -Raw)
$results = @()
Push-Location $root
try {
    $revision = git rev-parse --short HEAD
    if (git status --porcelain -- src/main loader/src/main) { $revision += '-dirty' }
    $base = "build/srp-bench-$revision-$(Get-Date -Format yyyyMMdd-HHmmss)"
    for ($i = 1; $i -le $Runs; $i++) {
        $dir = "$base/run-$i"
        New-Item -ItemType Directory -Path "$dir/mods/1.12.2", "$dir/scripts" | Out-Null
        Copy-Item -LiteralPath $jar.FullName -Destination "$dir/mods/1.12.2"
        Set-Content "$dir/scripts/benchmark.js" $script
        Set-Content "$dir/eula.txt" 'eula=true'
        Set-Content "$dir/server.properties" @(
            'server-ip=127.0.0.1', 'server-port=0', 'online-mode=false', 'level-seed=785839101',
            'view-distance=8', 'simulation-distance=8', 'difficulty=hard', 'generate-structures=false',
            'level-type=minecraft:flat',
            'generator-settings={"biome":"minecraft:plains","layers":[{"block":"minecraft:bedrock","height":1},{"block":"minecraft:dirt","height":2},{"block":"minecraft:grass_block","height":1}]}'
        )
        Write-Host "Run $i/$Runs in $dir"
        .\gradlew.bat runServerSubTest --no-daemon "-PsubTestDir=$dir" '-PautostopTicks=920' `
            '-PselfTests=false' '-PserverScript=scripts' '-PserverScriptMod=srparasites' *> "$dir/gradle.log"
        $line = Select-String -LiteralPath "$dir/gradle.log" -Pattern 'SRP_BENCH (\{.*\})'
        if ($LASTEXITCODE -ne 0 -or @($line).Count -ne 1) { throw "Benchmark failed. See $dir/gradle.log" }
        $result = $line.Matches[0].Groups[1].Value | ConvertFrom-Json
        $results += $result
        $results | Export-Csv "$base/results.csv" -NoTypeInformation
        $result
    }
} finally {
    Pop-Location
}
