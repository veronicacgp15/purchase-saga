# 🛒 Purchase Saga

> Sistema de compra online distribuido con **Java 21**, **Spring Boot 3.3**, **Apache Kafka**, **PostgreSQL** y **Keycloak**.

Cuatro microservicios coordinados por un orquestador mediante el patrón **Saga**: flujo feliz hasta `COMPLETED` y compensación automática si un paso falla (por ejemplo, pago rechazado).

---

## 📦 Qué contiene el proyecto

| Módulo | Contenido |
|--------|-----------|
| 🎯 `saga-orchestrator` | API REST, orquestación de la saga, seguridad OAuth2, Swagger |
| 📋 `order-service` | Gestión de pedidos |
| 📦 `inventory-service` | Reserva y liberación de stock |
| 💳 `payment-service` | Cobros y reembolsos |
| 🧩 `saga-common` | Comandos, eventos, DTOs, Outbox, observabilidad (MDC/Kafka) |
| 🧪 `e2e-tests` | Prueba end-to-end de la saga con Testcontainers |
| 📮 `postman/` | Colección para probar la API sin escribir requests a mano |
| 🐳 `docker-compose.yml` | PostgreSQL, Kafka y Keycloak en local |

### 🏗️ Patrones implementados

| Patrón | Descripción |
|--------|-------------|
| 🔄 Saga orquestado | Coordinación centralizada con compensación |
| 🗄️ Database per service | Una base PostgreSQL por microservicio |
| 📤 Transactional Outbox | Publicación fiable de eventos a Kafka |
| 🔁 Idempotencia | Tabla `processed_events` ante reintentos de Kafka |
| 🔍 Observabilidad | Actuator + propagación de `sagaId` en logs (MDC) |

### 🧰 Stack

| Capa | Tecnología |
|------|------------|
| ☕ Runtime | Java 21, virtual threads |
| 🍃 Framework | Spring Boot 3.3.5 |
| 📨 Mensajería | Spring Kafka, Apache Kafka 3.8 |
| 🐘 Persistencia | Spring Data JPA, PostgreSQL 16 |
| 🔐 Seguridad | Spring Security OAuth2, Keycloak 26 |
| 📖 API | springdoc-openapi (Swagger UI) |
| ✅ Tests | JUnit 5, Testcontainers |
| 🛠️ Build | Maven (monorepo) |

---

## 🗺️ Arquitectura

```mermaid
flowchart LR
    Client[🧑 Postman / Navegador] -->|HTTP + JWT| Orch[🎯 saga-orchestrator]
    Client -->|Login OAuth2| KC[🔐 Keycloak]
    KC -->|JWT| Orch
    Orch <-->|Kafka| Order[📋 order-service]
    Orch <-->|Kafka| Inv[📦 inventory-service]
    Orch <-->|Kafka| Pay[💳 payment-service]
    Orch --> DB1[(orchestrator)]
    Order --> DB2[(orders)]
    Inv --> DB3[(inventory)]
    Pay --> DB4[(payments)]
```

Solo el **orquestador** expone API al cliente. El resto de servicios se comunican por **Kafka**.

| Servicio | Puerto | Health | Base de datos |
|----------|--------|--------|---------------|
| 🎯 saga-orchestrator | `8080` | `/actuator/health` | `orchestrator` |
| 📋 order-service | `8081` | `/actuator/health` | `orders` |
| 📦 inventory-service | `8082` | `/actuator/health` | `inventory` |
| 💳 payment-service | `8083` | `/actuator/health` | `payments` |

| Infra (Docker) | Puerto |
|----------------|--------|
| 🐘 PostgreSQL | `5434` |
| 📨 Kafka | `9092` |
| 🔐 Keycloak | `8180` |

---

## 🔄 Flujo de una compra

El orquestador avanza paso a paso. Cada paso envía un **comando** y espera un **evento** antes de continuar:

```mermaid
flowchart TD
    Start([🧑 POST /api/purchases]) --> S1
    S1[1️⃣ Crear pedido<br/>📋 order-service] --> S2
    S2[2️⃣ Reservar stock<br/>📦 inventory-service] --> S3
    S3[3️⃣ Procesar pago<br/>💳 payment-service] --> S4
    S4[4️⃣ Aprobar pedido<br/>📋 order-service] --> Done([✅ COMPLETED])

    S3 -.pago rechazado.-> C1[↩️ Liberar stock]
    C1 --> C2[↩️ Cancelar pedido]
    C2 --> Fail([❌ FAILED])

    style Done fill:#1b5e20,color:#fff
    style Fail fill:#b71c1c,color:#fff
    style Start fill:#0d47a1,color:#fff
```

| # | Paso | Servicio | Si falla... |
|---|------|----------|-------------|
| 1️⃣ | Crear pedido | 📋 order | — |
| 2️⃣ | Reservar stock | 📦 inventory | cancela el pedido |
| 3️⃣ | Procesar pago | 💳 payment | libera stock + cancela pedido |
| 4️⃣ | Aprobar pedido | 📋 order | — |

> ✅ **Flujo feliz:** los 4 pasos terminan → `COMPLETED`
> ❌ **Compensación:** si el pago falla, el orquestador deshace los pasos anteriores → `FAILED`

---

## 🚀 Cómo probarlo paso a paso

### ✅ Requisitos previos

- ☕ **Java 21**
- 🛠️ **Maven 3.9+**
- 🐳 **Docker Desktop** (abierto y corriendo)

---

### 1️⃣ Levantar la infraestructura

Desde la raíz del proyecto:

```bash
docker compose up -d
```

⏳ Espera **~60 segundos** y comprueba que los tres contenedores estén activos:

```bash
docker ps
```

Debes ver: `saga-postgres`, `saga-kafka`, `saga-keycloak`.

---

### 2️⃣ Configurar Keycloak (solo la primera vez)

1. 🌐 Abre [http://localhost:8180](http://localhost:8180) → entra con `admin` / `admin`
2. Crea el **realm** `purchase-saga`
3. Crea el **rol** `CUSTOMER`
4. Crea el **usuario** `demo` / `demo123` (password **no temporal**) y asígnale el rol `CUSTOMER`
5. Crea el **client** `saga-orchestrator` con:
   - ✅ Standard flow: **ON**
   - ✅ Direct access grants: **ON**
   - ❌ Client authentication: **OFF**
   - 🔗 Redirect URIs: `http://localhost:8080/login/oauth2/code/*`
   - 🔗 Web origins: `http://localhost:8080`

---

### 3️⃣ Compilar el proyecto

```bash
mvn clean install -DskipTests
```

✅ Debe terminar con `BUILD SUCCESS`.

---

### 4️⃣ Arrancar los 4 microservicios

Abre **una terminal por servicio** (4 en total), desde la raíz:

```bash
mvn -pl saga-orchestrator spring-boot:run
```
```bash
mvn -pl order-service spring-boot:run
```
```bash
mvn -pl inventory-service spring-boot:run
```
```bash
mvn -pl payment-service spring-boot:run
```

✅ En cada terminal debe aparecer `Started ...Application` sin errores de Postgres ni Kafka.

---

### 5️⃣ Probar con Postman

📥 Importa la colección: `postman/purchase-saga.postman_collection.json`

Ejecuta las peticiones **en este orden**:

| # | Petición | Resultado esperado |
|---|----------|-------------------|
| ❤️ | **Health** (x4) | `"status": "UP"` en cada servicio |
| 🔑 | **Obtener token JWT** | `200 OK` → guarda `accessToken` automáticamente |
| 🛒 | **Compra exitosa** (`paymentToken: OK`) | `202 Accepted` + `sagaId` |
| 🔎 | **Consultar estado de saga** | repite cada 2–3 s hasta ver `COMPLETED` |

> 💡 El token y el `sagaId` se guardan **solos** en variables de la colección. No tienes que copiarlos a mano.

**Estados que verás al consultar:**

| Estado | Significado |
|--------|-------------|
| 🟡 `PENDING` | Recién iniciada |
| 🔵 `IN_PROGRESS` | Pasos en ejecución |
| 🟢 `COMPLETED` | Compra exitosa |
| 🟠 `COMPENSATING` | Deshaciendo pasos tras un error |
| 🔴 `FAILED` | Falló con compensación aplicada |

---

### 6️⃣ Probar la compensación (opcional)

1. 🛒 Ejecuta **Compra con pago fallido** (`paymentToken: FAIL`)
2. 🔎 Consulta el estado hasta ver 🔴 `FAILED`

Verás cómo el orquestador **libera el stock** y **cancela el pedido** automáticamente.

---

### 📊 Variables de la colección

| Variable | Valor por defecto |
|----------|-------------------|
| `baseUrl` | `http://localhost:8080` |
| `keycloakUrl` | `http://localhost:8180` |
| `accessToken` | Se rellena al obtener el token |
| `sagaId` | Se rellena al crear una compra |

### 🌐 Alternativas a Postman

| Opción | URL |
|--------|-----|
| Login web | [http://localhost:8080/login](http://localhost:8080/login) → `demo` / `demo123` |
| Perfil autenticado | [http://localhost:8080/me](http://localhost:8080/me) |
| Swagger UI | [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html) |

> En Swagger: **Authorize** → pega el `accessToken` (sin el prefijo `Bearer`).

---

## 🧪 Tests automatizados

```bash
# Integración (orquestador + order)
mvn -pl saga-orchestrator,order-service test

# E2E (4 servicios con Testcontainers)
mvn clean install -DskipTests
mvn test -pl e2e-tests
```

Los tests de API usan perfil `test` (sin Keycloak). La seguridad y el flujo completo de saga se validan con Postman.

---

## 📁 Estructura del repositorio

```
purchase-saga/
├── saga-common/              # Commands, events, outbox, observabilidad
├── saga-orchestrator/        # API REST, saga, Keycloak, Swagger
├── order-service/
├── inventory-service/
├── payment-service/
├── e2e-tests/
├── postman/
├── docker-compose.yml
└── pom.xml
```

---

## 🆘 Solución de problemas

| Problema | Qué revisar |
|----------|-------------|
| `Connection refused` | `docker compose up -d`; espera ~30 s |
| Error JDBC Postgres | Puerto 5434; contenedor `saga-postgres` activo |
| Saga en `PENDING` indefinido | Los 4 microservicios deben estar corriendo |
| `401 Unauthorized` | Token expirado → vuelve a **Obtener token JWT** |
| `403 Forbidden` en POST | Usuario `demo` sin rol `CUSTOMER` en Keycloak |
| `invalid_client` al pedir token | Client `saga-orchestrator`: Direct access grants ON |
| Puerto 8080 en uso | Cierra instancia anterior del orquestador |

---

## 📚 Referencia técnica

**📤 Transactional Outbox** — los eventos se guardan en `outbox_message` dentro de la transacción de negocio; `OutboxPublisher` los envía a Kafka en segundo plano.

**🔍 Observabilidad** — `sagaId` en headers HTTP, headers Kafka y MDC. Patrón de log:

```yaml
logging:
  pattern:
    level: "%5p [${spring.application.name:},sagaId=%X{sagaId:-}]"
```

**🔐 Seguridad**

| Endpoint | Acceso |
|----------|--------|
| `POST /api/purchases` | JWT + rol `CUSTOMER` |
| `GET /api/purchases/{id}` | JWT autenticado |
| `/actuator/health` | Público |
| `/swagger-ui/**` | Público (la API sigue requiriendo token) |
