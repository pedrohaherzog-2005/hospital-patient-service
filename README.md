# Hospital Patient Service

Trabalho de Observabilidade, SRE e Engenharia de Confiabilidade de Sistemas. Adaptação da proposta 6.2 (cadastro de clientes) para pacientes fictícios. A aprovação da adaptação pelo professor ainda deve ser confirmada. Aplicação didática, não destinada a uso clínico.

## Arquitetura

```mermaid
flowchart LR
 P[PowerShell] --> A[Spring Boot no Windows :8080]
 A --> H[(H2 memória)]
 A --> M[Actuator / Micrometer]
 subgraph Docker Compose
 PR[Prometheus :9090]
 G[Grafana :3000]
 G --> PR
 end
 PR -->|scrape a cada 15 s| M
```

## Execução no Windows

Pré-requisitos: JDK 21, Docker Desktop iniciado, PowerShell 5.1 ou 7, internet no primeiro build. Maven global é opcional. O `mvnw.cmd` incluído é um bootstrap PowerShell próprio (não o wrapper oficial Apache); baixa Maven 3.9.9 e verifica SHA-512. Se já tiver Maven, use `mvn` no lugar de `.\mvnw.cmd`. Execute na raiz do projeto:

```powershell
java -version
docker compose version
.\mvnw.cmd -version
.\mvnw.cmd clean test
$env:HOSPITAL_LAB_ENABLED='true'
.\mvnw.cmd spring-boot:run
```

Deixe o terminal aberto. O modo laboratório aceita o cabeçalho X-Lab-Failure para produzir HTTP 503 controlado; desligado por padrão. Em outro PowerShell, na raiz:

```powershell
docker compose -f observabilidade/docker-compose.yml up -d
docker compose -f observabilidade/docker-compose.yml ps
Invoke-RestMethod http://localhost:8080/actuator/health
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\smoke-test.ps1
```

- API: http://localhost:8080/api/patients
- Métricas: http://localhost:8080/actuator/prometheus
- Prometheus: http://localhost:9090/targets (job hospital deve estar UP)
- Grafana: http://localhost:3000 (admin/admin; alterar senha quando solicitado). Dashboards na pasta Hospital SRE. Alert rules em Alerting. Fonte Prometheus provisionada automaticamente.

## API

| Método | Rota | Resultado esperado |
|---|---|---|
| POST | /api/patients | 201 |
| GET | /api/patients | 200 |
| GET | /api/patients/{id} | 200 ou 404 |
| PUT | /api/patients/{id} | 200 |
| DELETE | /api/patients/{id} | 204 (não internado) |
| POST | /api/patients/{id}/admit | 200 |
| POST | /api/patients/{id}/discharge | 200 |
| GET | /api/patients/admitted | 200 |

Exemplo JSON: `{"name":"Paciente Ficticio","cpf":"12345678901","email":"teste@example.invalid","phone":"00000000000","birthDate":"1990-01-01"}`. CPF fictício validado por formato de 11 dígitos, sem verificação de dígitos verificadores. CPF único. Data passada e e-mail válido. HTTP 400 para payload inválido, 404 inexistente, 409 duplicidade/transição inválida/conflito concorrente. Internação somente quando não internado; alta somente quando internado. H2 em memória perde dados ao reiniciar. Não há autenticação; use apenas localmente e com dados fictícios.

## SLIs / SLOs

Janela móvel de 30 dias: p95 de latência HTTP < 250 ms; taxa de erros internos < 0,5%; sucesso >= 99,5%. As requisições elegíveis são HTTP 2xx e 5xx da API de pacientes; 4xx excluídos do SLI de erro (falhas de validação acompanhadas separadamente). Latência inclui todas as requisições da API. SLI baseado em tráfego observado não detecta indisponibilidade sem tráfego; ServiceDown acompanha falhas de scrape separadamente. O teste cliente registra também falhas de transporte, ausentes das métricas de servidor.

Error Budget = 0,005 × requisições elegíveis. Consumo (%) = taxa de erro na janela / 0,005 × 100. Burn Rate = taxa de erro na janela / 0,005. Ex.: 2% de erro corresponde a 4x. Sem tráfego elegível, indicador indisponível (não assume 100% de sucesso). Em laboratório, os painéis de 30 dias representam somente o histórico disponível, não comprovam cumprimento mensal.

## Instrumentação

- Counter `hospital_patients_operations_total{operation=...}`: operações concluídas (create/get/list/update/delete/admit/discharge/admitted).
- Counter `hospital_validation_errors_total`: payload inválido; `hospital_operations_errors_total`: falhas internas tratadas e simuladas.
- Gauge `hospital_patients_total`, `hospital_patients_admitted`, `hospital_operations_active` (operações de negócio em andamento).
- Timer `hospital_operations_duration_seconds_bucket`: latência das operações por nome; `hospital_http_duration_seconds_bucket`: latência HTTP da API.
- Counter `hospital_http_requests_total{status=...}`: tráfego HTTP incluindo 503 simulados.
- Saturação técnica: conexões Hikari ativas / máximo, CPU e operações em andamento. Labels de cardinalidade limitada; nunca CPF, nome ou ID.
- Logs JSON ECS do Spring Boot, sem payloads nem dados pessoais nas mensagens próprias. Não é uma garantia de anonimização de logs de terceiros; não usar dados reais. ELK não incluído por ser opcional.

## Teste de carga e incidente

Em PowerShell separado, aguarde pelo menos 30 segundos após iniciar o Prometheus. Execute:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\load-test.ps1 -Seconds 120 -Workers 4
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\simulate-failure.ps1 -Seconds 150 -Workers 4
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\load-test.ps1 -Seconds 120 -Workers 4
```

O primeiro script gera tráfego normal, o segundo 30% de falhas solicitadas por cabeçalho (modo laboratório precisa estar ligado); o terceiro demonstra recuperação. Cada script exporta CSV e JSON em docs/results. O script mede latência do cliente e percentil por posição; o Prometheus estima percentis por buckets. Os valores não precisam ser iguais. A regra HighErrorRate (>0,5% por 30 s) e HighBurnRate (>10x por 30 s) usam janela curta de 1 min para a demonstração. ServiceDown verifica up. Durante o incidente, abra Grafana > Alerting > Alert rules e capture o estado Firing antes de recuperar. O intervalo de avaliação do grupo de alertas deve ser 30s (múltiplo do scheduler de 10s); manter scrape_interval do Prometheus em 15s. As regras são provisionadas; se necessário confira o datasource e as expressões. Não há envio externo de notificações configurado.

## Evidências obrigatórias e entrega

As evidências coletadas estão em docs/screenshots: 01-golden-signals.png, 02-error-budget-normal.png, 03-load-test.png, 04-actuator-prometheus.png e 05-prometheus-target-up.png. A captura 06-alert-firing.png confirma HighErrorRate e HighBurnRate em Firing, ServiceDown em Normal e Health OK nas três regras. As cinco categorias obrigatórias foram documentadas. O relatório consolidado contém resultados reais do cenário normal. Recomenda-se registrar também resultados quantitativos do incidente, recuperação e operações hospitalares; preencher os integrantes e confirmar a aprovação do tema antes da entrega.

Confira `mvn clean test`, target UP, alertas, dashboards, arquivos do relatório e README. Commit e push no GitHub. Compartilhe acesso de leitura com o professor e envie um e-mail de confirmação com o assunto `Pos.TR.SRE.26` e link do repositório. Prazo conforme cronograma da disciplina.

## Troubleshooting

- Maven não encontrado: utilize `.\mvnw.cmd`; primeira execução depende de rede e Java 21 no PATH.
- Target DOWN: confirme aplicação rodando em 8080, firewall local e host.docker.internal; `docker exec hospital-prometheus wget -qO- http://host.docker.internal:8080/actuator/prometheus`.
- No data: gere tráfego e aguarde scrapes; confira intervalo do painel (Last 30 minutes).
- Grafana: `docker logs hospital-grafana`; se houver erro de intervalo 15s incompatível com scheduler de 10s, ajuste `interval: 30s` no YAML de `observabilidade/grafana/provisioning/alerting/` e execute `docker compose -f observabilidade/docker-compose.yml up -d --no-deps --force-recreate grafana`. Confira provisionamento. Prometheus: `docker logs hospital-prometheus`.
- Grafana Health Error / DNS `lookup prometheus`: confirme os dois serviços com `docker compose -f observabilidade/docker-compose.yml ps -a`, inicie ambos com `up -d` e teste `docker exec hospital-grafana wget -qO- http://prometheus:9090/-/ready`. Preserve a URL interna `http://prometheus:9090` e a rede compartilhada. SMTP não é necessário para o alerta local.
- Encerrar: Ctrl+C no terminal Java; `docker compose -f observabilidade/docker-compose.yml stop` para preservar os containers; `down` remove os containers e a rede. Para limpar volumes de laboratório, acrescente `-v` (remove histórico e configurações persistidas). Desative a variável de falhas: `Remove-Item Env:HOSPITAL_LAB_ENABLED`.

## Resultado observado (06/12/2026)

Teste normal: 3.868 requisições elegíveis, 0 falhas, p95 cliente 38,38 ms, 4 workers, 120 s configurados e throughput estimado de 32,23 req/s. Prometheus target UP. Os arquivos CSV/JSON originais estão em docs/results e foram conferidos: 3.479 HTTP 200, 389 HTTP 201, média 17,11 ms, p99 52,28 ms e máximo 998,84 ms. A evidência de alertas Firing está em docs/screenshots. Não foram recebidos resultados quantitativos do incidente e da recuperação.

## Referências

Rômulo F. Douro. Especificação de Trabalho Prático em Grupo (30/11/2026), seções 2–7; Guia Prático: Sistema de Gestão de Tarefas com Observabilidade Local (Windows Puro), 27/09/2026; Apostila complementar e aulas 01–03 fornecidas na disciplina. Implementação própria adaptada ao domínio, gerada com auxílio de IA; revisar e validar antes de entregar.
