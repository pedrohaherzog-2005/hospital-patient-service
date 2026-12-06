param([int]$Seconds = 150, [int]$Workers = 4)
& "$PSScriptRoot\load-test.ps1" -Seconds $Seconds -Workers $Workers -FailurePercent 30
