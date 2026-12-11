<p align="center">
  <img src="https://capsule-render.vercel.app/api?type=waving&color=F5F0E6&height=160&section=header&text=OFNI-MAKER&fontSize=48&fontColor=2D5016&animation=fadeIn&fontAlignY=38&desc=おふに・めーかー&descAlignY=18&descSize=16&descAlign=50" />
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Angular-19-C84B31?style=flat-square&logo=angular&logoColor=white" />
  <img src="https://img.shields.io/badge/Tailwind_CSS-3.4-06B6D4?style=flat-square&logo=tailwindcss&logoColor=white" />
  <img src="https://img.shields.io/badge/Spring_Boot-4.0-2D5016?style=flat-square&logo=spring&logoColor=white" />
  <img src="https://img.shields.io/badge/Java-25-9B8B7A?style=flat-square&logo=openjdk&logoColor=white" />
  <img src="https://img.shields.io/badge/Maven-3.9-D4A574?style=flat-square&logo=apachemaven&logoColor=white" />
  <img src="https://img.shields.io/badge/PostgreSQL-17-4169E1?style=flat-square&logo=postgresql&logoColor=white" />
  <img src="https://img.shields.io/badge/ONNX_Runtime-1.26-8B7355?style=flat-square&logo=nvidia&logoColor=white" />
  <img src="https://img.shields.io/badge/Ollama-Local-2D5016?style=flat-square&logo=ollama&logoColor=white" />
  <img src="https://img.shields.io/badge/Docker-Compose-2496ED?style=flat-square&logo=docker&logoColor=white" />
  <img src="https://img.shields.io/badge/Flyway-Migrations-CC0000?style=flat-square&logo=flyway&logoColor=white" />
  <img src="https://img.shields.io/badge/OpenAPI-Swagger-85EA2D?style=flat-square&logo=swagger&logoColor=black" />
  <img src="https://img.shields.io/badge/Prometheus-Metrics-E6522C?style=flat-square&logo=prometheus&logoColor=white" />
</p>

<p align="center">
  <b>Closet virtual · Local-first · IA sin nubes</b><br/>
  <sub>Tu guardarropa, inteligente. 100 % local, 100 % tuyo.</sub>
</p>

---

## Vision

**OFNI-Maker** nace de una idea simple: tu ropa merece un gestor inteligente que respete tu privacidad.

En un mundo donde cada foto que subes a una "nube" se vuelve producto, OFNI corre **todo localmente** — desde la clasificacion de prendas hasta la generacion de outfits. No enviamos tus datos a ningun servidor externo. Tu guardarropa vive en tu maquina, en tu telefono, bajo tu control.

El nombre viene del japones *ofuni* (おふに / 御服に) — "para tu vestimenta". Porque creemos que la tecnologia debe adaptarse a ti, no al reves.

---

## Features principales

- **Clasificacion automatica de prendas** — Subi una foto y el modelo IA identifica tipo, categoria, material y atributos visuales al instante (ONNX MobileNetV4 + Ollama vision fallback).
- **Extraccion de paleta cromatica** — Cada prenda analizada genera sus colores HEX dominantes para combinar como un profesional.
- **Puntuacion termica** — Las prendas reciben un score de calor y cobertura (1-5) para saber que ponerte segun la temporada.
- **Outfits por clima** — Conecta con el clima de tu ciudad y recibe combinaciones armonicas generadas por IA local.
- **Offline-first** — Sin conexion? Sin problema. Todo funciona localmente con sincronizacion cuando vuelvas.
- **Multiplataforma** — Web (Angular 19 + Tailwind), Android e iOS via Capacitor desde un mismo codigo base.
- **Observabilidad** — Prometheus + Grafana + Actuator health checks + structured logging.

---

## Como surge

OFNI comenzo como un proyecto personal para resolver un problema cotidiano: tener un armario lleno de ropa y "no tener que ponerme". La clave no era comprar mas, sino **conocer mejor lo que ya tenia**.

Con un modelo de clasificacion de prendas ya entrenado (MobileNetV4 + ONNX), el siguiente paso es construir el backend que de vida a todo el sistema: APIs para gestionar el guardarropa, logica de outfits, conexion a base de datos y mas.

---

## Estado actual

| Modulo | Estado |
| :--- | :--- |
| Modelo de clasificacion IA | ✅ Listo (ver `ai-models/`) |
| Backend Spring Boot | ✅ API completa + Swagger + Flyway + Actuator |
| Frontend Angular/Tailwind | 🚧 En desarrollo (Fase 1: Models) |
| Base de datos / persistencia | ✅ PostgreSQL + Flyway migrations |
| Docker / infraestructura local | ✅ Compose completo (backend, PG, Ollama, withoutbg) |
| CI/CD | 🚧 Pendiente (GitHub Actions) |
| Tests | 🚧 Pendiente (JUnit5 + Testcontainers + Cypress) |

---

## Quick Start (para developers)

```bash
# 1. Clonar
git clone https://github.com/JkVely/Ofni-Maker.git
cd Ofni-Maker

# 2. Configurar variables de entorno
cp .env.example .env
# Edita .env con tus secrets (JWT_SECRET, DATABASE_PASSWORD, etc.)

# 3. Levantar infraestructura completa (PostgreSQL + Ollama + withoutbg + Backend)
docker compose up -d

# 4. Verificar salud de servicios
docker compose ps
curl http://localhost:8080/actuator/health
curl http://localhost:8080/swagger-ui.html

# 5. Frontend (terminal separada)
cd frontend
npm install
npm run start     # http://localhost:4200
```

> **Documentacion detallada del stack tecnico en la [Wiki](https://github.com/JkVely/Ofni-Maker/wiki).**
> **API Docs (Swagger UI):** `http://localhost:8080/swagger-ui.html`
> **OpenAPI Spec:** `http://localhost:8080/v3/api-docs`
> **Health/Metrics:** `http://localhost:8080/actuator/health` | `http://localhost:8080/actuator/prometheus`

---

## Paleta cromatica OFNI

| Token | Hex | Uso principal |
| :--- | :--- | :--- |
| `Washi` | `#F5F0E6` | Fondo general, papel japones |
| `Sumi` | `#2C2C2C` | Texto principal, tinta |
| `Moss` | `#2D5016` | Acentos primarios, botones confirmacion |
| `Akane` | `#C84B31` | Acentos secundarios, alertas suaves |
| `Stone` | `#9B8B7A` | Texto terciario, bordes, deshabilitado |
| `Wood` | `#D4A574` | Detalles estructurales, hover states |

---

## Arquitectura

```mermaid
gitGraph
    commit id: "m1" tag: "init"
    branch backend
    checkout backend
    commit id: "m2" tag: "spring-boot-4"
    commit id: "m3" tag: "jwt-auth"
    commit id: "m4" tag: "flyway-migrations"
    commit id: "m5" tag: "onnx-ollama-ai"
    commit id: "m6" tag: "openapi-swagger"
    commit id: "m7" tag: "actuator-prometheus"
    checkout main
    merge backend tag: "v0.1.0"
    branch frontend
    checkout frontend
    commit id: "m8" tag: "angular-19"
    commit id: "m9" tag: "tailwind-v3"
    commit id: "m10" tag: "pwa-offline"
    checkout main
    merge frontend tag: "v0.2.0"
```

---

## Variables de entorno (.env)

```bash
# Backend
SPRING_PROFILES_ACTIVE=docker
JWT_SECRET=clave-segura-de-al-menos-32-caracteres-cambia-en-produccion
JWT_EXPIRATION=86400000

# Database
DATABASE_USER=ofni
DATABASE_PASSWORD=password-seguro-cambia-en-produccion

# AI Services (opcional, defaults en docker-compose)
OLLAMA_BASE_URL=http://ollama:11434
WITHOUTBG_BASE_URL=http://withoutbg:5000

# Frontend (Vite/NG usa environment.ts, no VITE_*)
# VITE_API_BASE_URL=http://localhost:8080
```

---

## Modelos IA

| Modelo | Uso | Tamaño | Fuente |
|--------|-----|--------|--------|
| `fashionpedia_yolos.onnx` | Clasificacion rapida (ONNX) | ~122 MB | Fashionpedia / YOLOS |
| `mobilenetv4_clothing.onnx` | Clasificacion alternativa | ~39 MB | MobileNetV4 + DeepFashion2 |
| `qwen2.5vl:3b` | Vision + material (Ollama) | ~2.5 GB | Alibaba Qwen |
| `gemma4:e4b` | Generacion outfits rapido | ~1.5 GB | Google Gemma |

> Los modelos `.onnx` se gestionan con **Git LFS** (ver `.gitattributes`). Para clonar con LFS:
> ```bash
> git lfs install
> git clone https://github.com/JkVely/Ofni-Maker.git
> ```

---

## Estructura del proyecto

```
Ofni-Maker/
├── ai-models/           # Entrenamiento + exportacion ONNX (Python/uv)
│   ├── training/
│   └── pyproject.toml
├── backend/             # Spring Boot 4 + Java 25
│   ├── src/main/java/com/ofni/
│   │   ├── config/      # CORS, Async, H2 Console
│   │   ├── controller/  # REST endpoints (/api/*)
│   │   ├── dto/         # Request/Response records
│   │   ├── exception/   # GlobalExceptionHandler
│   │   ├── model/       # JPA Entities + Enums
│   │   ├── repository/  # Spring Data JPA
│   │   ├── security/    # JWT, RateLimit, UserPrincipal
│   │   ├── service/     # Business logic + AI integration
│   │   └── util/        # Mappers, helpers
│   ├── src/main/resources/
│   │   ├── db/migration/   # Flyway SQL migrations
│   │   └── application*.yml
│   ├── Dockerfile
│   └── pom.xml
├── frontend/            # Angular 19 + Tailwind v3
│   ├── src/app/
│   │   ├── models/      # TypeScript interfaces (Fase 1)
│   │   ├── services/    # HttpClient + API calls
│   │   ├── guards/      # AuthGuard
│   │   ├── interceptors/ # JWT Interceptor
│   │   ├── components/  # Layout, UI components
│   │   ├── pages/       # Lazy-loaded routes
│   │   └── pipes/       # Category/Slot labels (es-CO)
│   ├── angular.json
│   ├── tailwind.config.js
│   └── package.json
├── docker-compose.yml   # Stack completo
├── .env.example
├── .gitattributes       # Git LFS config
└── README.md
```

---

## API Endpoints principales

| Metodo | Endpoint | Descripcion | Auth |
|--------|----------|-------------|------|
| POST | `/api/auth/register` | Registro usuario | No |
| POST | `/api/auth/login` | Login + JWT | No |
| GET | `/api/cloths` | Listar prendas usuario | Sí |
| POST | `/api/cloths` | Subir prenda (multipart) | Sí |
| GET | `/api/cloths/{id}` | Detalle prenda | Sí |
| PUT | `/api/cloths/{id}` | Actualizar prenda | Sí |
| DELETE | `/api/cloths/{id}` | Borrar prenda | Sí |
| GET | `/api/outfits` | Listar outfits | Sí |
| POST | `/api/outfits/generate` | Generar outfit por IA | Sí |
| GET | `/api/weather?lat&lon` | Temperatura actual | Sí |

---

## Desarrollo local (sin Docker)

```bash
# Backend
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=local -DskipTests

# Frontend
cd frontend
npm install
npm run start

# Ollama (instalar localmente)
ollama pull qwen2.5vl:3b
ollama pull gemma4:e4b
ollama serve

# withoutbg (Python)
pip install rembg[gpu]
rembg s --host 0.0.0.0 --port 5000
```

---

## Testing

```bash
# Backend tests (requiere Docker para Testcontainers)
cd backend
./mvnw test

# Frontend tests
cd frontend
npm run test        # Jest + Testing Library
npm run e2e         # Cypress
```

---

## Licencia

MIT — Libre para usar, modificar y distribuir.

---

<p align="center">
  <img src="https://capsule-render.vercel.app/api?type=waving&color=2D5016&height=80&section=footer" />
</p>

<p align="center">
  <b>OFNI-Maker</b> · おふに・めーかー · <i>「少ないもので、豊かに」</i>
</p>