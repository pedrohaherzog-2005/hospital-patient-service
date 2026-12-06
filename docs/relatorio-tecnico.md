# Hospital Patient Service — Relatório técnico

Disciplina: Observabilidade, SRE e Engenharia de Confiabilidade de Sistemas  
Professor: Rômulo F. Douro  
Integrantes: Pedro Henrique Alvarenga Herzog  
Versão consolidada com evidências de 06/12/2026.

## 1. Domínio e justificativa
API REST de gestão de pacientes fictícios, adaptada da proposta 6.2 (Cadastro de Clientes). Cadastro, consulta, atualização, exclusão, internação e alta permitem estudar indicadores operacionais e confiabilidade sem utilizar prontuários reais. A aprovação da adaptação pelo professor ainda precisa ser confirmada.

## 2. SLIs, SLOs e Error Budget
A janela móvel proposta é de 30 dias. O SLO de latência HTTP p95 é inferior a 250 ms; a taxa de erros internos deve ser inferior a 0,5%; o objetivo de sucesso é de pelo menos 99,5% das requisições elegíveis (2xx e 5xx). Respostas 4xx são monitoradas separadamente. Error Budget = 0,005 × requisições elegíveis; consumo (%) = taxa de erro / 0,005 × 100; Burn Rate = taxa de erro / 0,005. Sem tráfego elegível, o indicador é indefinido. A janela observada no laboratório não comprova o SLO mensal.

## 3. Arquitetura
PowerShell envia requisições à API Spring Boot no Windows (8080), com persistência H2 em memória. Micrometer e Actuator expõem métricas. Prometheus (9090), em Docker Compose, coleta o endpoint host.docker.internal:8080/actuator/prometheus a cada 15 segundos. Grafana (3000) consulta Prometheus e avalia alertas.

## 4. Instrumentação
Counters registram operações, falhas e requisições HTTP; Gauges representam pacientes e operações ativas; Timers com histogramas registram latências. A saturação técnica é acompanhada por CPU e conexões Hikari. O README descreve logs JSON ECS sem dados cadastrais nas mensagens próprias. O Actuator recebido comprova Gauge e Histogram; a captura não demonstra Counter de forma explícita. Os dashboards Golden Signals e SRE estão comprovados; Hospital Operations não foi capturado. As regras HighErrorRate, HighBurnRate e ServiceDown foram provisionadas e avaliadas com Health OK na Figura 6. O intervalo de avaliação é 30 s.

## 5. Evidências reais

### Figura 1 — Golden Signals
![Golden Signals](screenshots/01-golden-signals.png)

Latência p95 HTTP aproximadamente 8–11 ms; pico de tráfego próximo de 34 req/s; erros internos em zero nos pontos registrados; pico Hikari de 10% e CPU próxima de 5%. Operações ativas em zero nos pontos amostrados não significa ausência de operações entre coletas.

### Figura 2 — SRE e Error Budget
![SRE e Error Budget](screenshots/02-error-budget-normal.png)

Sucesso observado de 100%, orçamento consumido de 0% e restante de 100%; Burn Rate em zero nos pontos com dados. As cores vermelhas dos indicadores positivos sugerem thresholds visuais inadequados, não falha do SLO.

### Figura 3 — Resultado do teste de carga
![Resultado do teste de carga](screenshots/03-load-test.png)

Resumo JSON exibido no VS Code: 3.868 requisições elegíveis, nenhuma falha, p95 cliente de 38,38 ms, quatro workers e duração configurada de 120 s.

### Figura 4 — Métricas customizadas
![Métricas customizadas](screenshots/04-actuator-prometheus.png)

Exposição de hospital_operations_active (Gauge) e hospital_operations_duration_seconds_bucket (Histogram), com buckets da operação create.

### Figura 5 — Prometheus Target UP
![Prometheus Target UP](screenshots/05-prometheus-target-up.png)

Job hospital com 1/1 target UP; coleta de host.docker.internal:8080/actuator/prometheus. Evidência adicional de integração.

### Figura 6 — Alertas em estado Firing
![Alertas em estado Firing](screenshots/06-alert-firing.png)

HighErrorRate e HighBurnRate em Firing; ServiceDown em Normal. As três regras apresentam Health OK e intervalo de avaliação de 30 s. Evidência de detecção de degradação sem falha de avaliação. A imagem não quantifica a taxa de erro nem o Burn Rate do incidente.

## 6. Resultados e interpretação
| Cenário | Requisições | p95 cliente (ms) | Erros (%) | Burn Rate |
|---|---:|---:|---:|---:|
| Normal | 3.868 | 38,38 | 0 | 0 (observado) |
| Incidente | Não informado | — | — | Alerta Firing |
| Recuperação | Não enviado | — | — | — |

No teste normal, 3.868 requisições elegíveis foram processadas sem falhas, com quatro workers e duração configurada de 120 s. O throughput estimado é 3.868 / 120 = 32,23 req/s. O p95 do cliente (38,38 ms) está abaixo de 250 ms; o p95 HTTP observado no servidor (aproximadamente 8–11 ms) também está abaixo da meta durante os pontos exibidos. As duas medições não são diretamente equivalentes: o cliente inclui transporte e processamento local; o servidor usa histogramas e janelas de agregação. O orçamento de erros permaneceu intacto no painel observado. Não se conclui disponibilidade mensal a partir desse ensaio. Os arquivos originais em `docs/results/` foram conferidos: 3.479 respostas HTTP 200 e 389 HTTP 201, total de 3.868, sem falhas. A média de latência foi 17,11 ms, p99 (posição ceil(0,99 × N)) de 52,28 ms e máximo de 998,84 ms. O p95 por posição (38,3824 ms) confirma os 38,38 ms do JSON. O throughput é estimado pela duração configurada, não por tempo cronometrado. A captura de alertas confirma o disparo; não foram enviados CSV/JSON do incidente nem da recuperação, portanto não há comparação quantitativa desses cenários.

## 7. Dificuldades e melhorias
O Grafana apresentou Exited (1) e porta 3000 inacessível. Os logs identificaram intervalo de avaliação de 15 s incompatível com o scheduler de 10 s. A correção indicada foi alterar o intervalo de alertas para 30 s, sem alterar o scrape do Prometheus. O acesso ao Grafana foi comprovado nas capturas posteriores. Também foi identificado diretório de plugins ausente, aviso secundário; a criação foi recomendada, mas não confirmada. Na avaliação dos alertas, o Grafana também registrou falha DNS (`lookup prometheus on 127.0.0.11:53: no such host`) e HTTP 502. Foi orientado iniciar ambos os serviços e verificar a rede compartilhada e o endereço `http://prometheus:9090`. A captura posterior mostra Health OK; o comando exato que resolveu a falha não foi informado. O aviso SMTP não impede a avaliação local e não há envio de e-mail validado. Recomenda-se revisar thresholds dos painéis de sucesso e orçamento restante, ampliar a janela de testes e preservar resultados brutos. Limitações didáticas: H2 volátil, ausência de autenticação, falhas artificiais e histórico curto. Melhorias: persistência, autenticação, testes concorrentes, tracing distribuído e alertas multi-janela.

## 8. Conclusão
As cinco categorias de evidências exigidas foram reunidas. O ambiente demonstrou coleta, visualização e detecção de degradação; o teste normal apresentou resultados compatíveis com os SLOs de referência. A avaliação mensal e a comparação quantitativa do incidente e da recuperação permanecem fora das evidências disponíveis. O projeto é didático, não destinado a uso clínico.

## Referências
DOURO, Rômulo F. Especificação de Trabalho Prático em Grupo (30/11/2026); Guia Prático: Sistema de Gestão de Tarefas com Observabilidade Local (Windows Puro), 27/09/2026; Apostila complementar e aulas 01–03 da disciplina.
