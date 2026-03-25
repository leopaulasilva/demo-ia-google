# ⚡ Reactive AI Streaming Gateway (Spring WebFlux)

Backend reativo para **streaming de respostas de IA em tempo real**, inspirado na arquitetura usada por plataformas modernas de chat com LLM.

Projeto demonstra como construir um **AI Gateway não-bloqueante, escalável e pronto para produção**, com controle de concorrência, supervisão de streams e persistência de histórico.

---

# ⭐ Por que esse projeto existe

A maioria dos exemplos de chat com IA na internet:

❌ usa controller bloqueante
❌ não controla lifecycle de stream
❌ permite respostas sobrepostas
❌ vaza memória
❌ não escala
❌ não trata cancelamento do browser

Este projeto mostra **como fazer certo.**

---

# 🧠 Arquitetura

```
                 🌐 CLIENTE (Browser / Mobile / App)
                               │
                               ▼
                    ┌─────────────────────┐
                    │   ChatController    │
                    │   SSE Endpoint      │
                    └─────────┬───────────┘
                              │ Flux<String>
                              ▼
                    ┌─────────────────────┐
                    │     ChatService     │
                    │ Orquestra Streaming │
                    └───────┬─────────────┘
                            │
        ┌───────────────────┼────────────────────┐
        ▼                   ▼                    ▼
┌───────────────┐  ┌────────────────┐  ┌──────────────────┐
│ SessionManager│  │ StreamRegistry │  │ HistoryRepository │
└───────────────┘  └────────────────┘  └──────────────────┘
                            │
                            ▼
                    ┌─────────────────────┐
                    │     LLM Gateway     │
                    │  (Streaming Tokens) │
                    └─────────────────────┘
```

---

# 🚀 Funcionalidades

## ⚡ Streaming Reativo de Tokens

* Server Sent Events (SSE)
* entrega incremental de tokens
* UX natural de chat
* latência reduzida

Fluxo:

```
request → subscribe → tokens → complete
```

---

## 🧵 Arquitetura Non-Blocking

Event Loop do Netty nunca é bloqueado.

Chamadas bloqueantes são isoladas em:

```
Schedulers.boundedElastic()
```

Permite integração segura com:

* Redis
* JDBC
* SDKs legacy
* IO externo

---

## 🧯 Controle Global de Concorrência

Limite de streams simultâneos:

```
Semaphore(100)
```

Quando atingido:

```
⚠️ Muitas sessões simultâneas. Tente novamente.
```

Protege:

* infraestrutura
* modelo LLM
* custo de tokens

---

## 🔁 Apenas 1 Stream Ativo por Sessão

Nova pergunta cancela resposta anterior automaticamente.

```
single-active-stream-per-session
```

Benefícios:

* evita respostas sobrepostas
* evita desperdício de tokens
* mantém histórico consistente

---

## 🧠 Gerenciamento de Sessão

Cada sessão:

* é criada sob demanda
* destruída ao final do stream
* isolada por sessionId

Previne:

* memory leak
* contexto stale
* streams zumbis

---

## 📡 Supervisão de Streams

`StreamRegistry` atua como:

```
Reactive Stream Supervisor
```

Responsável por:

* registrar streams ativos
* cancelar duplicados
* limpar recursos
* proteger contra race conditions

---

## 💾 Persistência de Histórico

Após o término do stream:

```
histórico atualizado → persistido async
```

Garante continuidade da conversa.

---

## 📊 Expected Benchmark (Estimativa)

⚠️ Depends on hardware / LLM latency / token size.

Example Load Profile
Metric	Expected
Concurrent Streams	2k – 8k
Token Latency	30–120ms
Memory per Session	~40–120 KB
CPU Pattern	IO Bound
Cancellation Reaction	< 5ms

With horizontal scaling:

10k+ concurrent chat streams possible

---

## 📊 Observabilidade

Logs estruturados:

```
event=stream_request_received
event=duplicate_stream_cancelled
event=controller_stream_completed
event=session_destroyed
event=llm_stream_finished
```

Permite:

* tracing
* debugging
* análise de throughput
* diagnóstico de cancelamento do cliente

---

# 🔌 Endpoint

```
GET /chat/stream
```

Parâmetros:

| Param     | Descrição               |
| --------- | ----------------------- |
| msg       | mensagem do usuário     |
| sessionId | identificador da sessão |

Exemplo:

```
http://localhost:8080/chat/stream?msg=oi&sessionId=user1
```

Resposta:

```
Content-Type: text/event-stream
```

---

# ⚙️ Modelo de Threads

| Camada     | Blocking permitido |
| ---------- | ------------------ |
| Controller | ❌                  |
| Service    | ❌                  |
| Gateway    | ❌                  |
| Repository | ✅ boundedElastic   |

---

# 📈 Mentalidade de Performance

Projeto desenhado para:

* alto throughput
* baixa latência
* consumo controlado de memória
* escalabilidade horizontal
* cancelamento imediato de streams

---

# 🧩 Decisões de Arquitetura

### Por que SSE e não WebSocket?

* mais simples de escalar
* funciona com HTTP padrão
* suportado nativamente no browser
* ideal para streaming unidirecional

### Por que cancelar streams anteriores?

* UX real de chat
* evita custo duplicado
* simplifica consistência

---

# ▶️ Como subir o projeto

## ✅ Pré-requisitos

* Java 21
* Gradle ou Maven
* Redis (opcional se usar persistência)

---

## 🚀 Rodar local

### Gradle

```
./gradlew bootRun
```

Windows:

```
gradlew.bat bootRun
```

---

### Maven

```
./mvnw spring-boot:run
```

Windows:

```
mvnw.cmd spring-boot:run
```

---

## 🔥 Testar streaming

Abrir no browser:

```
http://localhost:8080/chat/stream?msg=hello&sessionId=test
```

Ou via curl:

```
curl -N "http://localhost:8080/chat/stream?msg=hello&sessionId=test"
```

---

# 🛣️ Roadmap

* heartbeat SSE
* circuit breaker por modelo
* limite de tokens por sessão
* timeout de sessão idle
* store distribuído de sessões
* métricas de streaming
* adaptive backpressure
* roteamento multi-LLM

---

# 🎯 Objetivo

Demonstrar uma arquitetura moderna de:

```
AI Streaming Backend Production-Ready
```

com Spring WebFlux.

---
# 🐳 Deploy com Docker + ☸️ Kubernetes

Esta seção mostra como executar o **Reactive AI Streaming Gateway** em ambiente containerizado e pronto para escalar horizontalmente.

---

# 🐳 Docker

## 📦 Build da imagem

Na raiz do projeto:

```bash
docker build -t reactive-ai-gateway .
```

---

## ▶️ Rodar container

```bash
docker run -p 8080:8080 reactive-ai-gateway
```

Testar:

```bash
curl -N "http://localhost:8080/chat/stream?msg=hello&sessionId=test"
```

---

## ⭐ Dockerfile exemplo

```dockerfile
FROM eclipse-temurin:21-jdk

WORKDIR /app

COPY build/libs/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java","-jar","app.jar"]
```

---

# ☸️ Kubernetes Deploy

## 📄 deployment.yaml

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: ai-streaming-gateway
spec:
  replicas: 3
  selector:
    matchLabels:
      app: ai-streaming-gateway
  template:
    metadata:
      labels:
        app: ai-streaming-gateway
    spec:
      containers:
        - name: gateway
          image: reactive-ai-gateway:latest
          ports:
            - containerPort: 8080
          resources:
            requests:
              memory: "512Mi"
              cpu: "300m"
            limits:
              memory: "1Gi"
              cpu: "1000m"
```

---

## 📄 service.yaml

```yaml
apiVersion: v1
kind: Service
metadata:
  name: ai-streaming-service
spec:
  selector:
    app: ai-streaming-gateway
  ports:
    - port: 80
      targetPort: 8080
  type: LoadBalancer
```

---

## ▶️ Aplicar no cluster

```bash
kubectl apply -f deployment.yaml
kubectl apply -f service.yaml
```

---

# 📈 Escalando Streaming de IA

Escalar pods:

```bash
kubectl scale deployment ai-streaming-gateway --replicas=10
```

Arquitetura permite:

* múltiplos pods consumindo streams SSE
* balanceamento de sessões
* isolamento de falhas
* aumento linear de throughput

---

# 🧠 Observação Importante (Produção)

Para ambientes reais recomenda-se:

* Session Store distribuído (Redis)
* Sticky Session ou Session Token Routing
* Circuit Breaker para LLM Gateway
* Horizontal Pod Autoscaler
* Timeout global de streaming
* Métricas Prometheus + Grafana

---

# 🚀 Resultado

Com Kubernetes o sistema pode suportar:

```text
dezenas de milhares de streams concorrentes
```

dependendo da latência do modelo de IA e tamanho dos tokens.

---
# ☸️ Helm Chart Production — Reactive AI Streaming Gateway

Helm Chart completo para deploy do **Reactive AI Streaming Gateway** com Redis distribuído e suporte a escala horizontal.

---

# 📁 Estrutura

```
reactive-ai-gateway/
  Chart.yaml
  values.yaml
  charts/
  templates/
      deployment.yaml
      service.yaml
      ingress.yaml
      hpa.yaml
      configmap.yaml
      secret.yaml
      pdb.yaml
```

---

# 📄 Chart.yaml

```
apiVersion: v2
name: reactive-ai-gateway
description: Production AI Streaming Gateway
type: application
version: 0.2.0
appVersion: "1.0"

dependencies:
  - name: redis
    version: 18.1.5
    repository: https://charts.bitnami.com/bitnami
```

---

# 📄 values.yaml

```
replicaCount: 3

image:
  repository: reactive-ai-gateway
  tag: latest
  pullPolicy: IfNotPresent

service:
  port: 80
  targetPort: 8080

ingress:
  enabled: true
  host: ai-gateway.local

redis:
  architecture: standalone
  auth:
    enabled: false

resources:
  limits:
    cpu: 1000m
    memory: 1Gi
  requests:
    cpu: 300m
    memory: 512Mi

autoscaling:
  enabled: true
  minReplicas: 3
  maxReplicas: 20
  cpu: 70

llm:
  apiKey: CHANGEME
```

---

# 📄 templates/deployment.yaml

```
apiVersion: apps/v1
kind: Deployment
metadata:
  name: {{ .Release.Name }}
spec:
  replicas: {{ .Values.replicaCount }}
  selector:
    matchLabels:
      app: {{ .Release.Name }}
  template:
    metadata:
      labels:
        app: {{ .Release.Name }}
    spec:
      containers:
        - name: gateway
          image: "{{ .Values.image.repository }}:{{ .Values.image.tag }}"
          ports:
            - containerPort: {{ .Values.service.targetPort }}

          envFrom:
            - configMapRef:
                name: {{ .Release.Name }}
            - secretRef:
                name: {{ .Release.Name }}

          livenessProbe:
            httpGet:
              path: /actuator/health
              port: 8080
            initialDelaySeconds: 30
            periodSeconds: 15

          readinessProbe:
            httpGet:
              path: /actuator/health
              port: 8080
            initialDelaySeconds: 10
            periodSeconds: 10

          resources:
            {{- toYaml .Values.resources | nindent 12 }}
```

---

# 📄 templates/service.yaml

```
apiVersion: v1
kind: Service
metadata:
  name: {{ .Release.Name }}
spec:
  type: ClusterIP
  selector:
    app: {{ .Release.Name }}
  ports:
    - port: {{ .Values.service.port }}
      targetPort: {{ .Values.service.targetPort }}
```

---

# 📄 templates/ingress.yaml

```
{{- if .Values.ingress.enabled }}
apiVersion: networking.k8s.io/v1
kind: Ingress
metadata:
  name: {{ .Release.Name }}
spec:
  rules:
    - host: {{ .Values.ingress.host }}
      http:
        paths:
          - path: /
            pathType: Prefix
            backend:
              service:
                name: {{ .Release.Name }}
                port:
                  number: {{ .Values.service.port }}
{{- end }}
```

---

# 📄 templates/configmap.yaml

```
apiVersion: v1
kind: ConfigMap
metadata:
  name: {{ .Release.Name }}
data:
  REDIS_HOST: "{{ .Release.Name }}-redis-master"
  SERVER_PORT: "8080"
```

---

# 📄 templates/secret.yaml

```
apiVersion: v1
kind: Secret
metadata:
  name: {{ .Release.Name }}
type: Opaque
stringData:
  LLM_API_KEY: "{{ .Values.llm.apiKey }}"
```

---

# 📄 templates/hpa.yaml

```
{{- if .Values.autoscaling.enabled }}
apiVersion: autoscaling/v2
kind: HorizontalPodAutoscaler
metadata:
  name: {{ .Release.Name }}
spec:
  scaleTargetRef:
    apiVersion: apps/v1
    kind: Deployment
    name: {{ .Release.Name }}
  minReplicas: {{ .Values.autoscaling.minReplicas }}
  maxReplicas: {{ .Values.autoscaling.maxReplicas }}
  metrics:
    - type: Resource
      resource:
        name: cpu
        target:
          type: Utilization
          averageUtilization: {{ .Values.autoscaling.cpu }}
{{- end }}
```

---

# 📄 templates/pdb.yaml

```
apiVersion: policy/v1
kind: PodDisruptionBudget
metadata:
  name: {{ .Release.Name }}
spec:
  minAvailable: 1
  selector:
    matchLabels:
      app: {{ .Release.Name }}
```

---

# ▶️ Deploy

```
helm dependency update
helm install ai-gateway ./reactive-ai-gateway
```

---

# 🚀 Resultado

Esse chart já suporta:

* múltiplos pods streaming SSE
* histórico distribuído via Redis
* rollout seguro
* autoscale baseado em CPU
* ingestão via Ingress
* isolamento de secrets
* probes de saúde
* proteção contra eviction

Arquitetura pronta para:

```
10k → 100k streams concorrentes (horizontal scaling)
```

---
# 🌍 Arquitetura Global Cloud — AI Streaming Streaming Gateway
![img.png](img.png)


---

# ⭐ Curtiu?

Deixe uma estrela ⭐
Abra uma issue 💬
Contribua 🚀
