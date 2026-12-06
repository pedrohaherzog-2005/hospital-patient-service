$ErrorActionPreference = 'Stop'
$url = 'http://localhost:8080/api/patients'
$cpf = ('{0:00000000000}' -f (Get-Random -Minimum 100000000 -Maximum 999999999))
$body = @{name = 'Paciente Ficticio'; cpf = $cpf; email = 'teste@example.invalid'; birthDate = '1990-01-01' } | ConvertTo-Json
$p = Invoke-RestMethod $url -Method Post -Body $body -ContentType 'application/json'
$id = $p.id
Invoke-RestMethod "$url/$id"
Invoke-RestMethod "$url/$id/admit" -Method Post
Invoke-RestMethod "$url/admitted"
Invoke-RestMethod "$url/$id/discharge" -Method Post
Invoke-RestMethod "$url/$id" -Method Delete
Invoke-RestMethod 'http://localhost:8080/actuator/health'
