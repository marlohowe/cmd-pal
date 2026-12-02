$ErrorActionPreference = "Stop"

$releaseDirectory = Join-Path $PSScriptRoot "release-signing"
$keystorePath = Join-Path $releaseDirectory "cmd-pal-release.p12"
$base64Path = Join-Path $releaseDirectory "ANDROID_KEYSTORE_BASE64.txt"

if (Test-Path $keystorePath) {
    throw "A signing keystore already exists at $keystorePath. Back it up before replacing it."
}

$keytool = Get-Command keytool -ErrorAction Stop
New-Item -ItemType Directory -Path $releaseDirectory -Force | Out-Null

& $keytool.Source -genkeypair -v `
    -keystore $keystorePath `
    -storetype PKCS12 `
    -alias cmd-pal-release `
    -keyalg RSA `
    -keysize 4096 `
    -validity 10000 `
    -dname "CN=CMD Pal Android"
if ($LASTEXITCODE -ne 0) {
    Remove-Item -LiteralPath $keystorePath -ErrorAction SilentlyContinue
    throw "keytool failed to create the release signing keystore."
}

$base64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes($keystorePath))
[IO.File]::WriteAllText($base64Path, $base64, [Text.Encoding]::ASCII)
Write-Output "Created the signing keystore and its Base64 value under $releaseDirectory."
Write-Output "Back up the .p12 file securely and keep the password you entered."
Write-Output "Do not commit either file. Upload the Base64 file content and password as repository Actions secrets."
