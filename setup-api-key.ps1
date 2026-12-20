$ErrorActionPreference = 'Stop'

Write-Host '=== PRO 30-BAND GLOBAL DSP - Setup Google API Key ==='
$gitignore = Join-Path (Get-Location) '.gitignore'
$localProps = Join-Path (Get-Location) 'local.properties'
if (-not (Test-Path $gitignore)) {
    New-Item -ItemType File -Path $gitignore | Out-Null
}
foreach ($pattern in @('local.properties', '*.jks', '*.keystore')) {
    if (-not (Select-String -Path $gitignore -SimpleMatch -Pattern $pattern -Quiet)) {
        Add-Content -Path $gitignore -Value $pattern
    }
}

$secure = Read-Host 'Masukkan GOOGLE_API_KEY' -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try {
    $key = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
} finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)
}
if ([string]::IsNullOrWhiteSpace($key)) {
    throw 'GOOGLE_API_KEY tidak boleh kosong.'
}

$lines = @()
if (Test-Path $localProps) {
    $lines = @(Get-Content $localProps | Where-Object { $_ -notmatch '^GOOGLE_API_KEY\s*=' })
}
$lines += "GOOGLE_API_KEY=$key"
[IO.File]::WriteAllLines($localProps, $lines, (New-Object Text.UTF8Encoding($false)))
Write-Host '[OK] GOOGLE_API_KEY tersimpan di local.properties (diabaikan oleh Git).'

$gh = Get-Command gh -ErrorAction SilentlyContinue
$remote = & git remote get-url origin 2>$null
if ($gh -and $LASTEXITCODE -eq 0 -and $remote) {
    $repo = $remote -replace '^(git@github.com:|https://github.com/)', '' -replace '\.git$', ''
    if ($repo -match '^[^/]+/[^/]+$') {
        $answer = Read-Host "Sinkronkan GOOGLE_API_KEY ke GitHub Secrets untuk $repo? [y/N]"
        if ($answer -match '^[Yy]$') {
            $key | & gh secret set GOOGLE_API_KEY --repo $repo
            if ($LASTEXITCODE -eq 0) {
                Write-Host '[OK] GOOGLE_API_KEY tersinkron ke GitHub Secrets.'
            } else {
                Write-Warning 'Gagal menyimpan GitHub Secret. Periksa autentikasi dan izin gh.'
            }
        }
    } else {
        Write-Host '[i] Remote origin tidak tampak seperti repository GitHub; secret tidak disinkronkan.'
    }
} else {
    Write-Host '[i] gh atau remote origin tidak tersedia; secret hanya disimpan secara lokal.'
}

$key = $null
Write-Host 'Selesai.'
