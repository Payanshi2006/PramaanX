# Run with pwsh after packaging the backend. Only a fresh, randomly named project is used.
$ErrorActionPreference = 'Stop'
$project = 'm3check' + [guid]::NewGuid().ToString('N')
$composeFile = Join-Path $PSScriptRoot '../../compose.m3.yaml'
function Invoke-DemoCompose {
    docker compose --project-name $project -f $composeFile @args
    if ($LASTEXITCODE) { throw "Compose operation failed: $($args[0])" }
}
function Wait-DemoBackend {
    for ($i = 0; $i -lt 150; $i++) {
        try {
            $response = Invoke-WebRequest "http://127.0.0.1:$env:M3_PORT/api/auth/register" -Method Post -Body '{}' -ContentType application/json -SkipHttpErrorCheck -TimeoutSec 3
            if ($response.StatusCode -eq 400) { return }
        } catch { }
        Start-Sleep -Seconds 2
    }
    docker compose --project-name $project -f $composeFile logs --tail 150 backend | Select-String 'Caused by:|APPLICATION FAILED' | Select-Object -Last 3
    throw 'Backend did not become ready'
}
function Invoke-DemoSql([string]$sql) {
    $sql | docker compose --project-name $project -f $composeFile exec -T db sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -N -B -u smartverify smartverify'
    if ($LASTEXITCODE) { throw 'Demo SQL failed' }
}
$env:DB_PASS = [guid]::NewGuid().ToString('N')
$env:JWT_SECRET = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
$env:GEMINI_API_KEY = ''
$env:GEMINI_MODEL = ''
$env:APP_SEED_DEMO_DATA = 'false'
$env:M3_PORT = Get-Random -Minimum 30000 -Maximum 45000
try {
    Invoke-DemoCompose up -d --wait --wait-timeout 220
    Wait-DemoBackend
    Invoke-DemoCompose exec -T backend sh -c 'test -z "$GEMINI_API_KEY" && test -z "$GEMINI_MODEL" && mkdir -p /data/uploads && echo demo > /data/uploads/check.txt'
    Invoke-DemoSql "INSERT INTO ai_analysis (created_at,updated_at,document_version_id,model_name,prompt_version,run_status,error_code) VALUES (NOW(),NOW(),1,'offline','1','FAILED','AI_UNAVAILABLE');"
    Invoke-DemoCompose stop backend
    Invoke-DemoCompose restart db
    $database = Invoke-DemoCompose ps -q db
    for ($i = 0; $i -lt 80; $i++) {
        if ((docker inspect --format '{{.State.Health.Status}}' $database) -eq 'healthy') { break }
        Start-Sleep -Seconds 3
    }
    if ((Invoke-DemoSql "SELECT COUNT(*) FROM ai_analysis WHERE model_name='offline';") -ne '1') {
        throw 'Analysis row missing after database restart'
    }
    Write-Output 'Database persistence verified'
    Invoke-DemoCompose start backend
    Wait-DemoBackend
    Invoke-DemoCompose exec -T backend grep -qx demo /data/uploads/check.txt
    $count = Invoke-DemoSql "SELECT COUNT(*) FROM ai_analysis WHERE model_name='offline' AND error_code='AI_UNAVAILABLE';"
    if ($count -ne '1') { throw 'Analysis row missing after restart' }
    Write-Output 'PASS: offline backend, stored analysis and upload survived restart'
} finally {
    Invoke-DemoCompose down --volumes
}
