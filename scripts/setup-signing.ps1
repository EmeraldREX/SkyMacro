# Run locally, after gh auth login. Never commit the resulting files.
$ErrorActionPreference = 'Stop'
$repo = 'EmeraldREX/SkyMacro'
$folder = Join-Path $env:LOCALAPPDATA 'SkyMacroSigning'
$key = Join-Path $folder 'skymacro.p12'
$passwordFile = Join-Path $folder 'signing.password'
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) { throw 'Install GitHub CLI first.' }
$keytool = if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\keytool.exe'))) { Join-Path $env:JAVA_HOME 'bin\keytool.exe' } else { (Get-Command keytool -ErrorAction Stop).Source }
& gh auth status
if ($LASTEXITCODE -ne 0) { throw 'Run gh auth login first.' }
New-Item -ItemType Directory -Path $folder -Force | Out-Null
if ((Test-Path $key) -ne (Test-Path $passwordFile)) { throw 'Incomplete local signing backup. Recover the original files; do not generate a new key.' }
if (-not (Test-Path $key)) {
    $confirmation = Read-Host 'Create FIRST signing key? If a key was ever configured, cancel and recover it. Type CREATE'
    if ($confirmation -cne 'CREATE') { throw 'Cancelled' }
    $bytes = New-Object byte[] 32
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    $env:SKYMACRO_LOCAL_PASSWORD = [Convert]::ToBase64String($bytes)
    try {
        & $keytool -genkeypair -alias skymacro -keyalg RSA -keysize 3072 -validity 12000 -storetype PKCS12 -keystore $key -storepass:env SKYMACRO_LOCAL_PASSWORD -dname 'CN=SkyMacro'
        if ($LASTEXITCODE -ne 0) { throw 'Key generation failed.' }
        [IO.File]::WriteAllText($passwordFile,$env:SKYMACRO_LOCAL_PASSWORD,[Text.Encoding]::ASCII)
    } finally { Remove-Item Env:SKYMACRO_LOCAL_PASSWORD -ErrorAction SilentlyContinue }
}
$env:SKYMACRO_LOCAL_PASSWORD = [IO.File]::ReadAllText($passwordFile)
try {
    & $keytool -list -storetype PKCS12 -keystore $key -storepass:env SKYMACRO_LOCAL_PASSWORD -alias skymacro
    if ($LASTEXITCODE -ne 0) { throw 'Key validation failed.' }
    $existing = & gh secret list --repo $repo --json name --jq '.[].name'
    if ($LASTEXITCODE -ne 0) { throw 'Cannot check repository secrets.' }
    if (($existing -contains 'SKYMACRO_KEYSTORE_B64') -or ($existing -contains 'SKYMACRO_KEYSTORE_PASSWORD')) {
        $confirmation = Read-Host 'Signing secrets already exist. Only proceed if this is the ORIGINAL key. Type SAMEKEY'
        if ($confirmation -cne 'SAMEKEY') { throw 'Cancelled to protect update compatibility.' }
    }
    [Convert]::ToBase64String([IO.File]::ReadAllBytes($key)) | & gh secret set SKYMACRO_KEYSTORE_B64 --repo $repo
    if ($LASTEXITCODE -ne 0) { throw 'Failed to register key.' }
    $env:SKYMACRO_LOCAL_PASSWORD | & gh secret set SKYMACRO_KEYSTORE_PASSWORD --repo $repo
    if ($LASTEXITCODE -ne 0) { throw 'Failed to register password.' }
} finally { Remove-Item Env:SKYMACRO_LOCAL_PASSWORD -ErrorAction SilentlyContinue }
Write-Host "Keep a secure backup of $folder. Never commit or share the files."
& gh workflow run build.yml --repo $repo --ref main
if ($LASTEXITCODE -ne 0) { throw 'Secrets registered, but workflow dispatch failed. Run Build Android APK manually in Actions.' }
