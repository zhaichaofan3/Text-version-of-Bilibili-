$ErrorActionPreference = 'Stop'
$verificationProject = Split-Path -Parent $PSScriptRoot
$verificationRoot = $verificationProject
$verificationDrive = $null
$verificationExit = 1

try {
    # Gradle 8.7 test workers fail to load classes from some non-ASCII Windows paths.
    if ($verificationProject -match '[^\x00-\x7F]') {
        $verificationDrive = @('Z', 'Y', 'X', 'W', 'V') | Where-Object {
            -not (Test-Path -LiteralPath "${_}:\")
        } | Select-Object -First 1
        if (-not $verificationDrive) { throw 'No free drive letter for verification.' }
        & subst.exe "${verificationDrive}:" $verificationProject
        if ($LASTEXITCODE -ne 0) { throw 'Failed to create temporary project alias.' }
        $verificationRoot = "${verificationDrive}:\"
    }
    & (Join-Path $verificationRoot 'gradlew.bat') -p $verificationRoot :app:assembleDebug :app:lintDebug :app:testDebugUnitTest --console=plain
    $verificationExit = $LASTEXITCODE
} finally {
    if ($verificationDrive) { & subst.exe "${verificationDrive}:" /D }
}
exit $verificationExit
