param([string]$BaseUrl = 'http://localhost:8080', [int]$Seconds = 120, [int]$Workers = 4, [ValidateRange(0, 100)][int]$FailurePercent = 0)
$ErrorActionPreference = 'Stop'
if ($Seconds -lt 10 -or $Workers -lt 1) { throw 'Use Seconds >= 10 e Workers >= 1' }
$null = Invoke-RestMethod "$BaseUrl/actuator/health"
$jobs = @(1..$Workers | ForEach-Object { Start-Job -ArgumentList $BaseUrl, $Seconds, $FailurePercent -ScriptBlock {
            param($url, $duration, $failure)
            $end = [DateTime]::UtcNow.AddSeconds($duration)
            $n = 0
            while ([DateTime]::UtcNow -lt $end) {
                $n++
                $sw = [Diagnostics.Stopwatch]::StartNew(); $code = 0
                try {
                    $headers = @{}; if ((Get-Random -Minimum 0 -Maximum 100) -lt $failure) { $headers['X-Lab-Failure'] = 'true' }
                    if ($n % 10 -eq 1) {
                        $cpf = ('{0:00000000000}' -f (Get-Random -Minimum 100000000 -Maximum 999999999))
                        $body = @{name = 'Paciente Ficticio'; cpf = $cpf; email = "p$cpf@example.invalid"; birthDate = '1990-01-01' } | ConvertTo-Json
                        $r = Invoke-WebRequest -UseBasicParsing -Uri "$url/api/patients" -Method Post -ContentType 'application/json' -Body $body -Headers $headers -TimeoutSec 10
                    }
                    else { $r = Invoke-WebRequest -UseBasicParsing -Uri "$url/api/patients" -Headers $headers -TimeoutSec 10 }
                    $code = [int]$r.StatusCode
                }
                catch { if ($_.Exception.Response) { $code = [int]$_.Exception.Response.StatusCode } }
                $sw.Stop(); [pscustomobject]@{Status = $code; Milliseconds = $sw.Elapsed.TotalMilliseconds }
                Start-Sleep -Milliseconds 100
            }
        } })
try { $rows = @($jobs | Wait-Job | Receive-Job) } finally { $jobs | Remove-Job -Force }
if ($rows.Count -eq 0) { throw 'Nenhuma requisicao coletada' }
$eligible = @($rows | Where-Object { $_.Status -ge 200 -and $_.Status -lt 300 -or $_.Status -ge 500 -or $_.Status -eq 0 })
$failed = @($eligible | Where-Object { $_.Status -ge 500 -or $_.Status -eq 0 })
$ordered = @($rows.Milliseconds | Sort-Object)
$p95 = $ordered[[Math]::Ceiling($ordered.Count * 0.95) - 1]
$rate = if ($eligible.Count) { [Math]::Round(100 * $failed.Count / $eligible.Count, 2) }else { 'N/A' }
$summary = [pscustomobject]@{Requests = $rows.Count; Eligible = $eligible.Count; Failures = $failed.Count; ErrorPercent = $rate; P95ms = [Math]::Round($p95, 2); RequestedFailurePercent = $FailurePercent; Workers = $Workers; Seconds = $Seconds }
$summary | Format-List
$rows | Group-Object Status | Select-Object Name, Count | Format-Table
$dir = Join-Path $PSScriptRoot '..\docs\results'; New-Item -ItemType Directory -Force $dir | Out-Null
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'; $rows | Select-Object Status, Milliseconds | Export-Csv (Join-Path $dir "$stamp-requests.csv") -NoTypeInformation
$summary | ConvertTo-Json | Set-Content (Join-Path $dir "$stamp-summary.json")
