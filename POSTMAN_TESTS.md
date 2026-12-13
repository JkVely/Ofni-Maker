# Pruebas de Postman — OFNI-Maker Backend (Local-First IA)

Todos los endpoints están bajo `http://localhost:8080`. Requiere autenticación JWT salvo los marcados como **público**.

## 1. Autenticación (público)

### Registro
```
POST /api/auth/register
Content-Type: application/json

{
  "username": "juan",
  "email": "juan@test.com",
  "password": "password123"
}
```
Respuesta esperada: `200 OK` con `{ token, userId, username }`.

### Login
```
POST /api/auth/login
Content-Type: application/json

{
  "username": "juan",
  "password": "password123"
}
```
Respuesta esperada: `200 OK` con token JWT. Guardar el `token` para usarlo en las p siguientes (header `Authorization: Bearer <token>`).

## 2. Prendas (requiere auth)

### Subir prenda (multipart)
```
POST /api/cloths
Content-Type: multipart/form-data

image: <archivo de foto de prenda>
```
Respuesta: `200 OK` con `ClothResponse` (incluye categoría, slot, material, paleta de colores, warmthScore, coverageScore).

### Listar prendas (paginado)
```
GET /api/cloths?page=0&size=20&sort=createdAt,desc
Authorization: Bearer <token>
```
Respuesta: `200 OK` con página de `ClothResponse`.

### Obtener prenda por ID
```
GET /api/cloths/{id}
Authorization: Bearer <token>
```

### Actualizar prenda
```
PUT /api/cloths/{id}
Content-Type: application/json
Authorization: Bearer <token>

{
  "name": "Mi remera favorita",
  "favorite": true
}
```

### Borrar prenda
```
DELETE /api/cloths/{id}
Authorization: Bearer <token>
```

### Prendas por slot
```
GET /api/cloths/slot/TOP
Authorization: Bearer <token>
```

## 3. Outfits (requiere auth)

### Listar outfits (paginado)
```
GET /api/outfits?page=0&size=20
Authorization: Bearer <token>
```

### Crear outfit manual
```
POST /api/outfits
Content-Type: application/json
Authorization: Bearer <token>

{
  "name": "Outfit de oficina",
  "description": "Outfit formal para trabajar",
  "season": "SPRING",
  "occasion": "WORK",
  "minTemperature": 18.0,
  "maxTemperature": 24.0,
  "clothIds": [1, 2, 3]
}
```

### Generar outfit con IA local (Gemma 4 E4B)
```
POST /api/outfits/generate
Content-Type: application/json
Authorization: Bearer <token>

{
  "occasion": "CASUAL",
  "latitude": -34.9011,
  "longitude": -56.1645
}
```
Respuesta: `200 OK` con `OutfitResponse` generado por IA local (Ollama + Gemma 4).

### Outfits por temperatura
```
GET /api/outfits/temperature?temp=22.0
Authorization: Bearer <token>
```

### Borrar outfit
```
DELETE /api/outfits/{id}
Authorization: Bearer <token>
```

## 4. Clima (requiere auth)

```
GET /api/weather?lat=-34.9011&lon=-56.1645
Authorization: Bearer <token>
```
Respuesta: `{ "temperature": 22.0, "unit": "°C" }` (vía Open-Meteo, fallback 20°C si falla).

## 5. IA Local — Modelos (público)

### Listar modelos disponibles
```
GET /api/ai/models
```
Respuesta: lista de modelos con `id`, `type`, `name`, `description`, `sizeMb`, `installed`, `source`, `pathOrUrl`.

### Modelo por defecto
```
GET /api/ai/models/default
```

### Configuración de IA
```
GET /api/ai/config
```

### Tipos de modelo
```
GET /api/ai/types
```

## 6. IA Local — Generación de Imagen (ComfyUI + Qwen-Image-2.1) (requiere auth)

### Estado de generación de imagen
```
GET /api/ai/image-generation/status
```
Respuesta: `{ available: true/false, model, provider, endpoint, note }`.
- `available: true` solo si ComfyUI está corriendo (`docker compose up -d comfyui`).

### Generar imagen de outfit
```
POST /api/ai/generate-image
Content-Type: application/json
Authorization: Bearer <token>

{
  "outfitId": 1,
  "styleReference": "casual, limpio, minimalista"
}
```
Respuesta: `200 OK` con estado `queued` e información del modelo. La imagen real se genera vía ComfyUI localmente.

### Virtual Try-On: "¿cómo luciría en mi?"
```
POST /api/ai/try-on
Content-Type: application/json
Authorization: Bearer <token>

{
  "inputImagePath": "/uploads/original/foto_persona.jpg",
  "outfitId": 1
}
```
Respuesta: `200 OK` con estado `queued`. ComfyUI procesa la imagen localmente (Qwen-Image-2.1 + inpainting).

### Generar imagen de un outfit existente (endpoint completo)
```
POST /api/ai/generate-image
Content-Type: application/json
Authorization: Bearer <token>

{
  "outfitId": 1,
  "styleReference": "studio lighting, neutral background, 8k"
}
```

## 7. Observabilidad (público)

### Health check
```
GET /actuator/health
```

### Métricas Prometheus
```
GET /actuator/prometheus
```

### Info
```
GET /actuator/info
```

## 8. API Docs (Swagger UI) (público)

```
GET /swagger-ui.html
GET /v3/api-docs
```

---

## Flujo completo recomendado (Postman)

1. **Registrar usuario** → `POST /api/auth/register`
2. **Login** → `POST /api/auth/login` (guardar token)
3. **Subir prenda** → `POST /api/cloths` (multipart con foto)
4. **Listar prendas** → `GET /api/cloths` (ver clasificación IA: categoría, slot, material, colores)
5. **Obtener clima** → `GET /api/weather?lat=&lon=`
6. **Generar outfit IA** → `POST /api/outfits/generate` (Gemma 4 local)
7. **Generar imagen del outfit** → `POST /api/ai/generate-image` (Qwen-Image-2.1 local vía ComfyUI)
8. **Try-on virtual** → `POST /api/ai/try-on` (persona + outfit, imagen local)

---

## Requisitos para que todo funcione localmente

```
docker compose up -d postgres ollama withoutbg comfyui backend
```

- **Ollama**: `ollama pull gemma4:e4b` y `ollama pull qwen2.5vl:3b`
- **ComfyUI**: instalar modelo `Qwen-Image-2.1-GGUF` (Q4_K_M) en `./comfyui/models/`
- **Backend**: `SPRING_PROFILES_ACTIVE=docker`

---

## Guardrails (evitar alucinaciones)

Los prompts de generación de imagen pasan por guardrails que bloquean:
- Contenido NSFW / violencia / desnudo
- Personas reales específicas (privacidad)
- Intentos de jailbreak / bypass de restricciones
- Prompts vacíos o demasiado cortos/largos

Si un prompt es bloqueado, el endpoint devuelve `400 Bad Request` con el motivo.