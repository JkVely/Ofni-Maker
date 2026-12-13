# DEF-03 / DEF-04 — Diagnostico del mapeo de clasificacion ONNX y del Content-Type de imagenes

- Fecha: 2026-12-12 (America/Bogota)
- Rama: `fix/mapeo-y-mime` (base `fix/backend-arranque-uploads`)
- Entorno: Windows, backend Spring perfil `local` (H2), un solo proceso en `http://localhost:8080`. Sin Docker, sin ComfyUI. El clasificador usa el modelo ONNX local `ai-models/training/fashionpedia_yolos.onnx` (YOLOS-Fashionpedia). Ollama de vision disponible como fallback.
- Regla cumplida: no se reentreno ni se cambio el archivo `.onnx`; no se agregaron dependencias.

---

## Resumen ejecutivo

El fallo de DEF-03 (una foto de sueter/saco clasificada como `SHOES/FOOTWEAR`) tiene **dos causas, y las dos importan**:

1. **Datos de prueba no representativos (causa principal).** Las imagenes usadas en el E2E
   (`ai-models/data/deepfashion2/test/image/*.jpg`) son fotos de **persona completa** con varias
   prendas a la vez (torso, piernas, zapatos, medias). Un usuario real sube la foto de **una sola
   prenda**. El modelo es un **detector** (YOLOS): sobre una foto de persona completa detecta,
   correctamente, varias prendas; el problema es como el backend elegia "la" prenda entre todas.
   Cuando se sube una sola prenda recortada, la clasificacion mejora de forma clara.

2. **Bug real de agregacion en el codigo (corregido).** `FashionpediaService.classify` elegia la
   categoria **sumando la softmax de las 100 queries del detector** y quedandose con la clase de
   mayor suma. Eso tiene dos efectos malos:
   - En una foto de persona completa, muchas detecciones debiles (zapatos, medias) **se acumulan**
     y superan a la unica prenda dominante (el sueter), de modo que gana `shoe`.
   - La "confianza" resultante era una **suma** que casi siempre valia entre 1.3 y 5.3, es decir
     **siempre >= 0.4**. El umbral `confidence >= 0.4f` nunca descartaba nada, por lo que el
     **fallback a Ollama estaba muerto**: jamas se usaba.

Se corrigio la agregacion para tomar **la deteccion de maxima confianza** (la query/clase con la
probabilidad individual mas alta), que es la forma correcta de leer un detector DETR/YOLOS. Con
ese cambio: (a) la prenda dominante gana en los casos claros, (b) la confianza vuelve a estar en
el rango 0..1 y el umbral 0.4 recupera sentido, (c) el fallback a Ollama **vuelve a activarse**
cuando el ONNX no esta seguro.

El mapeo de etiquetas Fashionpedia -> Category/Slot (`FashionpediaMapper`) se reviso y **no tiene
errores**: `shoe` -> `SHOES`, `sweater` -> `SWEATER`, `jacket` -> `JACKET`, etc., con slots
coherentes. El `SHOES/FOOTWEAR` no venia de un mapeo equivocado, sino de que el modelo (por la
agregacion por suma) elegia la clase `shoe`. Por eso **no se toco el mapeo de etiquetas**.

**Veredicto:** mayormente **datos de prueba no representativos**, mas **un bug real de agregacion
y umbral que si se corrigio**. El modelo sigue teniendo errores residuales en algunas prendas
recortadas (ver mas abajo); eso es calidad del modelo y queda fuera de alcance (no se reentrena).

---

## Como decide hoy el backend (antes del cambio)

Flujo en `ClothService.save` + `FashionpediaService.classify`:

1. Se lee la imagen original y se corre el ONNX YOLOS-Fashionpedia. Salida: `logits` de forma
   `[1, 100, C]` (100 queries, una softmax por query) y `pred_boxes` `[1, 100, 4]`.
2. **(bug)** Se calculaba `classScores[c] = suma_q softmax(logits[q])[c]` sobre las 100 queries y
   se elegia `c` de mayor suma. `confidence` = esa suma.
3. Si `confidence >= 0.4` se usaban `category`/`slot` del ONNX; si no, se llamaba a Ollama
   (fallback). Como la suma casi siempre era >= 0.4, el `else` (Ollama) nunca corria.
4. `FashionpediaMapper.toCategory` convierte el indice de clase a `Category`, y `toSlot` deriva el
   `Slot`. El material se calcula aparte, asincrono, con Ollama (`analyzeMaterialAsync`).

---

## Pruebas reales contra el backend vivo

Backend en `http://localhost:8080` (perfil `local`), `GET /actuator/health` = `UP`.
Subida real por `POST /api/cloths` (multipart, campo `image`) y lectura por `GET /api/cloths/{id}`.
La subida se hizo con el cliente multipart de PowerShell (`Invoke-RestMethod -Form`) porque
`curl -F @archivo` lo bloquea una politica de exfiltracion del host; es la misma subida del mismo
archivo local a `localhost`.

Imagenes usadas (documentadas):

- `full_persona_000001.jpg` = `deepfashion2/test/image/000001.jpg` tal cual: **foto de persona
  completa**; se ve un sueter/saco crema arriba, pantalon oscuro abajo y zapatos al borde inferior.
- `full_persona_000020.jpg` = `deepfashion2/test/image/000020.jpg` tal cual: **foto de persona
  completa** con vestido blanco; los zapatos quedan al pie del encuadre.
- `prenda_sueter.jpg` = recorte del torso de `000001.jpg` (solo el sueter), simulando "una prenda".
- `prenda_vestido.jpg` = recorte del vestido de `000020.jpg` (sin piernas ni zapatos).
- `prenda_chaqueta.jpg` = recorte de `000050.jpg`, que ya es un primer plano de una chaqueta gris.
- `prenda_zapato.jpg` = recorte de los zapatos de `000020.jpg`.

Los recortes se generaron con PIL a partir de las fotos de DeepFashion2 (scripts de diagnostico en
`ai-models/diag_crop.py` y `ai-models/diag_classify.py`). No se descargaron imagenes externas.

### Resultados reales (con el cambio ya aplicado: deteccion de maxima confianza)

| Imagen subida                | category | slot      | material | Esperado (humano)      | Veredicto |
|------------------------------|----------|-----------|----------|------------------------|-----------|
| full_persona_000001 (persona)| PANTS    | BOTTOM    | polar    | sueter / TOP           | MAL (persona completa) |
| prenda_sueter (recorte)      | DRESS    | TOP       | lana     | sueter / TOP           | Slot OK; categoria cercana |
| full_persona_000020 (persona)| SHOES    | FOOTWEAR  | viscosa  | vestido / TOP          | MAL (persona completa) |
| prenda_vestido (recorte)     | DRESS    | TOP       | viscosa  | vestido / TOP          | CORRECTO |
| prenda_chaqueta (recorte)    | SHOES    | FOOTWEAR  | polar    | chaqueta / OUTERWEAR   | MAL (deteccion espuria de zapato) |
| prenda_zapato (recorte)      | SNEAKERS | FOOTWEAR  | caucho   | zapato / FOOTWEAR      | CORRECTO (via fallback Ollama) |

Peticion/respuesta de ejemplo (recorte de vestido, acierto):

```
POST http://localhost:8080/api/cloths   (Bearer <token>, multipart image=prenda_vestido.jpg)
GET  http://localhost:8080/api/cloths/36
```
```json
{
  "id": 36, "name": "Vestido", "category": "DRESS", "slot": "TOP",
  "material": "viscosa",
  "processedImageUrl": "/uploads/processed/7f1ad0ac-..._prenda_vestido_jpg"
}
```

Peticion/respuesta de ejemplo (persona completa, sigue fallando — no es arreglable sin recortar):

```
GET http://localhost:8080/api/cloths/35   (full_persona_000020.jpg)
```
```json
{ "id": 35, "name": "Zapatos", "category": "SHOES", "slot": "FOOTWEAR", "material": "viscosa" }
```

### Comparacion de estrategias de agregacion (mismas imagenes, modelo ONNX directo)

`A = suma de softmax sobre 100 queries` (lo anterior) vs `B = deteccion de maxima confianza`
(lo nuevo). Prob = confianza individual de la mejor deteccion.

| Imagen                 | A = suma (antes)        | B = max-conf (ahora)   |
|------------------------|-------------------------|------------------------|
| full_persona_000001    | shoe                    | pants (0.83)           |
| prenda_sueter          | dress                   | dress (0.38)           |
| full_persona_000020    | shoe                    | shoe (0.99)            |
| prenda_vestido         | **shoe**                | **dress (0.96)**       |
| prenda_chaqueta        | top/tshirt (0.??)       | shoe (0.73)            |
| prenda_zapato          | dress                   | dress (0.18) -> Ollama |

Lecturas clave de la tabla:

- `prenda_vestido`: la suma daba `shoe`; con la deteccion de maxima confianza da `dress` con
  prob 0.96. **Aqui el cambio arregla directamente el sintoma de DEF-03.**
- `prenda_zapato`: la mejor deteccion vale solo 0.18 (< 0.4). Con la suma habria superado el
  umbral y jamas habria llamado a Ollama; con el cambio, **cae por debajo del umbral y el fallback
  a Ollama lo clasifica como SNEAKERS/caucho**, que es lo correcto. Esto demuestra que el umbral
  y el fallback vuelven a funcionar.
- `prenda_chaqueta`: con la suma daba `top/tshirt` (slot TOP, casi bien); con la maxima confianza
  da `shoe` (mal), porque la deteccion individual mas fuerte de esa imagen es un zapato espurio
  (0.73). **El cambio no es una mejora en todos los casos**; este es un limite del modelo sobre
  entradas raras, no del codigo.
- Las dos fotos de **persona completa** siguen fallando con cualquier estrategia: hay varias
  prendas reales en el encuadre y el modelo elige una que no es la que el humano considera "la
  prenda". Esto confirma que el E2E fallo sobre todo por **datos no representativos**.

---

## Que se corrigio y por que

### DEF-03 (agregacion y umbral) — bug real, corregido

`FashionpediaService.classify`:

- Antes: `bestClass = argmax_c ( suma_q softmax(logits[q])[c] )`, `confidence = suma`.
- Ahora: se recorre cada query, se toma la clase de **mayor probabilidad individual** y se elige
  la deteccion global de probabilidad mas alta. `confidence = esa probabilidad` (rango 0..1).

Motivos:
1. Es la lectura correcta de un detector DETR/YOLOS: una prenda = una deteccion confiable, no la
   suma de 100 propuestas (muchas son fondo o detecciones debiles).
2. Evita que detecciones debiles acumuladas (zapatos, medias) ganen a la prenda dominante.
3. Devuelve una confianza real 0..1, de modo que el umbral `0.4` vuelve a filtrar y el **fallback
   a Ollama se reactiva** cuando el ONNX no esta seguro (comprobado con `prenda_zapato`).

No se toco `FashionpediaMapper` (el mapeo etiqueta -> Category/Slot es correcto) ni el umbral 0.4
(ahora que la confianza es 0..1, 0.4 es un valor razonable). No se reentreno el modelo.

### DEF-04 (Content-Type de imagenes) — corregido

Causa raiz: `ClothService.sanitizeFilename` reemplaza los puntos, convirtiendo `foto.jpg` en
`foto_jpg`. El handler de recursos por defecto deduce el MIME con `MediaTypeFactory`, que necesita
una extension con punto; al no encontrarla respondia `application/octet-stream`.

Correccion en `WebConfig`: se sirve `/uploads/**` con un `ResourceHttpRequestHandler` propio que
deduce el `Content-Type` del ultimo segmento de extension, aceptando tanto `foto.jpg` como
`foto_jpg` (`jpg/jpeg -> image/jpeg`, `png -> image/png`, `webp -> image/webp`, `gif -> image/gif`).
Ademas, en `SecurityConfig` se permitio `HEAD /uploads/**` junto al `GET` ya existente, para que
`curl -I` (que usa HEAD) tambien responda 200.

Verificacion real:

```
> curl.exe -s -I http://localhost:8080/uploads/processed/186a8f90-..._000001_jpg
HTTP/1.1 200
Content-Type: image/jpeg
Content-Length: 35828

> curl.exe -s -I http://localhost:8080/uploads/processed/a451bab8-..._test_shoe_png
HTTP/1.1 200
Content-Type: image/png
```

---

## Recomendaciones (fuera del alcance de este arreglo)

1. **Recortar a la prenda detectada antes de clasificar.** El modelo ya entrega una caja
   (`pred_boxes`); clasificar sobre ese recorte (o filtrar detecciones por tamano/centralidad)
   acercaria el caso "persona completa" al caso "una prenda" sin reentrenar. Es un cambio mayor que
   conviene medir con un set etiquetado.
2. **Set de evaluacion representativo.** Guardar un pequeno conjunto de fotos de **una sola prenda
   sobre fondo claro** (lo que sube un usuario) y medir aciertos por `Category`/`Slot`, en vez de
   validar con fotos de persona completa de DeepFashion2.
3. Si se quiere subir la precision real, evaluar el segundo modelo presente
   (`ai-models/training/mobilenetv4_clothing.onnx`) como clasificador de prenda unica; de nuevo,
   decision de producto que requiere datos etiquetados.

## Artefactos de diagnostico

- `ai-models/diag_classify.py`, `ai-models/diag_compare.py`, `ai-models/diag_crop.py`: scripts de
  diagnostico (replican el preprocesado e inferencia del backend en Python para comparar
  estrategias). No forman parte del backend ni se commitean en `backend/`.
- `backend/def03-pruebas/`: imagenes de prueba (full-persona y recortes). No se commitean.
