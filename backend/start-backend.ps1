# ============================================================================
# DRISHTI SURAKSHA — Safe Backend Startup Script (No Hardcoded Passwords)
# ============================================================================
Set-Location $PSScriptRoot

$envLocalPath = Join-Path $PSScriptRoot ".env.local"
if (Test-Path $envLocalPath) {
    Get-Content $envLocalPath | ForEach-Object {
        $line = $_.Trim()
        if ($line -and -not $line.StartsWith("#") -and $line.Contains("=")) {
            $parts = $line.Split("=", 2)
            [Environment]::SetEnvironmentVariable($parts[0].Trim(), $parts[1].Trim(), "Process")
        }
    }
}

if (-not $env:DRISHTI_DB_USERNAME) {
    $env:DRISHTI_DB_USERNAME = "root"
}

if (-not $env:DRISHTI_DB_PASSWORD) {
    $secPwd = Read-Host "Enter MySQL password for '$($env:DRISHTI_DB_USERNAME)'" -AsSecureString
    $bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($secPwd)
    try {
        $env:DRISHTI_DB_PASSWORD = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
    } finally {
        [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    }
}

if (-not $env:DRISHTI_JWT_SECRET) {
    $bytes = New-Object byte[] 48
    [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    $env:DRISHTI_JWT_SECRET = [Convert]::ToBase64String($bytes)
}

Write-Host "Starting DRISHTI SURAKSHA backend on http://localhost:8080 ..." -ForegroundColor Green
mvn spring-boot:run "-Dspring-boot.run.jvmArguments=-Dspring.devtools.restart.enabled=false"
