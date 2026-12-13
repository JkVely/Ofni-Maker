package com.ofni.service;

import com.ofni.model.Category;
import com.ofni.model.Slot;
import org.bytedeco.javacpp.indexer.FloatIndexer;
import org.bytedeco.opencv.global.opencv_core;
import org.bytedeco.opencv.opencv_core.Mat;
import org.bytedeco.opencv.opencv_core.Rect;
import org.bytedeco.opencv.opencv_core.Size;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import ai.onnxruntime.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.bytedeco.opencv.global.opencv_imgcodecs.imread;
import static org.bytedeco.opencv.global.opencv_imgproc.*;

@Service
public class FashionpediaService {

    private static final Logger log = LoggerFactory.getLogger(FashionpediaService.class);

    @Value("${app.onnx.model-path}")
    private String modelPathStr;

    // Interruptor para el recorte a la caja detectada antes de clasificar. Por defecto activo;
    // ponerlo en false devuelve el comportamiento anterior (clasificar siempre la imagen completa),
    // util para comparar antes/despues y como salida rapida si el recorte diera problemas.
    @Value("${app.onnx.crop-before-classify:true}")
    private boolean cropBeforeClassify;

    private Path modelPath;
    private OrtEnvironment env;
    private OrtSession session;

    private static final int IMG_SIZE = 320;
    private static final int NUM_MAIN_CLASSES = 27;
    private static final int NUM_QUERIES = 100;

    // Umbral de confianza para recortar a la caja detectada y reclasificar ese recorte.
    // Debe ser alto: solo recortamos cuando la mejor deteccion es clara, para no amplificar
    // una caja equivocada en una deteccion dudosa (ahi preferimos clasificar la imagen completa).
    private static final float CROP_CONFIDENCE_THRESHOLD = 0.5f;
    // La caja debe ocupar al menos este fraccion del area de la imagen; una caja minuscula suele
    // ser una deteccion espuria (un boton, un detalle) y recortarla descartaria la prenda real.
    private static final float MIN_BOX_AREA_FRACTION = 0.03f;
    // Si la caja ya cubre casi toda la imagen, recortar no aporta nada (el recorte seria la misma
    // imagen) y solo gasta una inferencia extra, asi que lo omitimos.
    private static final float MAX_BOX_AREA_FRACTION = 0.9f;
    // Margen (padding) relativo que se anade a cada lado de la caja antes de recortar, para no
    // cortar bordes de la prenda (mangas, dobladillo) que ayudan a clasificar.
    private static final float CROP_PADDING_FRACTION = 0.08f;
    // Solo aceptamos el resultado del recorte si su confianza no es mucho peor que la de la imagen
    // completa. Si al recortar la confianza se desploma, el recorte probablemente aisló mal (o el
    // modelo duda sobre el recorte); en ese caso conservamos el resultado de la imagen completa.
    // Esto garantiza que el recorte nunca empeore un caso que ya estaba claro.
    private static final float CROP_ACCEPT_MARGIN = 0.15f;

    @PostConstruct
    void init() {
        this.modelPath = Path.of(modelPathStr);
        if (!Files.exists(modelPath)) {
            throw new RuntimeException("Fashionpedia ONNX model not found: " + modelPath);
        }
        try {
            env = OrtEnvironment.getEnvironment();
            var opts = new OrtSession.SessionOptions();
            session = env.createSession(modelPath.toString(), opts);
        } catch (OrtException e) {
            throw new RuntimeException("Failed to load Fashionpedia ONNX model", e);
        }
    }

    @PreDestroy
    void cleanup() {
        try { if (session != null) session.close(); } catch (OrtException ignored) {}
    }

    public record FashionpediaResult(
        int classIndex, float confidence, String label,
        Category category, Slot slot,
        float boxCx, float boxCy, float boxW, float boxH,
        int origW, int origH
    ) {}

    // Mejor deteccion cruda de una pasada del detector sobre una imagen (clase, confianza y caja
    // normalizada 0..1 en coordenadas de esa imagen).
    private record Detection(int classIndex, float confidence, float cx, float cy, float w, float h) {}

    public FashionpediaResult classify(String imagePath) {
        var img = imread(imagePath);
        if (img.empty()) {
            throw new IllegalArgumentException("Cannot read image: " + imagePath);
        }
        int origW = img.cols();
        int origH = img.rows();

        try {
            var full = detect(img);

            // Recorte a la caja detectada y reclasificacion de ese recorte.
            // Solo recortamos cuando la mejor deteccion de la imagen completa es clara y su caja
            // es "sana": ni minuscula (probable deteccion espuria) ni casi toda la imagen (recortar
            // no cambiaria nada). Asi el recorte nunca empeora el caso actual: en una deteccion
            // dudosa o una caja degenerada caemos al resultado de la imagen completa, exactamente
            // como antes. Sobre una foto de persona completa, recortar a la prenda dominante acerca
            // la entrada al caso "una sola prenda", que es como clasifica mejor este detector.
            var best = full;
            float boxArea = full.w() * full.h();
            boolean clearDetection = full.confidence() >= CROP_CONFIDENCE_THRESHOLD;
            boolean healthyBox = full.w() > 0 && full.h() > 0
                && boxArea >= MIN_BOX_AREA_FRACTION
                && boxArea <= MAX_BOX_AREA_FRACTION;

            if (cropBeforeClassify && clearDetection && healthyBox) {
                var cropRect = toCropRect(full, origW, origH);
                if (cropRect != null) {
                    try (var crop = new Mat(img, cropRect)) {
                        var cropDet = detect(crop);
                        // El resultado del recorte manda SOLO si su confianza se mantiene a la par de
                        // la imagen completa. Hemos aislado la prenda dominante, asi que normalmente
                        // su clasificacion es mas fiable; pero si la confianza del recorte se desploma
                        // (p.ej. el recorte quedo ambiguo), conservamos el resultado de la imagen
                        // completa para no empeorar un caso que ya estaba claro.
                        if (cropDet.confidence() >= full.confidence() - CROP_ACCEPT_MARGIN) {
                            best = cropDet;
                            log.debug("classify: recorte aceptado. completa={} conf={} area={} -> recorte={} conf={}",
                                FashionpediaMapper.labelAt(full.classIndex()), full.confidence(), boxArea,
                                FashionpediaMapper.labelAt(cropDet.classIndex()), cropDet.confidence());
                        } else {
                            log.debug("classify: recorte descartado (confianza cae). completa={} conf={} -> recorte={} conf={}",
                                FashionpediaMapper.labelAt(full.classIndex()), full.confidence(),
                                FashionpediaMapper.labelAt(cropDet.classIndex()), cropDet.confidence());
                        }
                    }
                }
            } else {
                log.debug("classify: sin recorte (crop={} clear={} healthyBox={} area={}). completa={} conf={}",
                    cropBeforeClassify, clearDetection, healthyBox, boxArea,
                    FashionpediaMapper.labelAt(full.classIndex()), full.confidence());
            }

            var label = FashionpediaMapper.labelAt(best.classIndex());
            var category = FashionpediaMapper.toCategory(best.classIndex());
            var slot = FashionpediaMapper.toSlot(category);

            return new FashionpediaResult(
                best.classIndex(), best.confidence(), label, category, slot,
                best.cx(), best.cy(), best.w(), best.h(), origW, origH
            );
        } catch (OrtException e) {
            throw new RuntimeException("Fashionpedia ONNX inference failed", e);
        }
    }

    // Corre el detector sobre una imagen y devuelve la deteccion de maxima confianza.
    //
    // YOLOS-Fashionpedia es un detector: cada una de las 100 queries propone una deteccion con su
    // propia probabilidad por clase. La prenda que el usuario subio es la deteccion mas confiada,
    // no la suma de todas las queries. Sumar la softmax sobre las 100 queries (como se hacia antes)
    // acumulaba muchas detecciones debiles o de fondo (zapatos, medias) y hacia que una foto de
    // persona completa cayera en SHOES aunque la prenda dominante fuera un sueter. Ademas esa suma
    // solia superar 1.0, por lo que el umbral de confianza 0.4 nunca descartaba nada y el fallback
    // a Ollama quedaba muerto. Tomamos la deteccion de maxima probabilidad: asi el umbral vuelve a
    // ser significativo y el resultado corresponde a la prenda mas visible.
    private Detection detect(Mat img) throws OrtException {
        try (var tensor = preprocess(img);
             var results = session.run(Map.of("pixel_values", tensor))) {

            var logitsTensor = (OnnxTensor) results.get("logits").orElseThrow();
            var boxesTensor = (OnnxTensor) results.get("pred_boxes").orElseThrow();
            var logits = (float[][][]) logitsTensor.getValue();
            var boxes = (float[][][]) boxesTensor.getValue();

            var bestClass = 0;
            var bestQ = 0;
            float bestProb = -1f;
            for (int q = 0; q < NUM_QUERIES; q++) {
                var probs = softmax(logits[0][q]);
                for (int c = 0; c < NUM_MAIN_CLASSES; c++) {
                    if (probs[c] > bestProb) {
                        bestProb = probs[c];
                        bestClass = c;
                        bestQ = q;
                    }
                }
            }

            var box = boxes[0][bestQ];
            return new Detection(bestClass, bestProb, box[0], box[1], box[2], box[3]);
        }
    }

    // Convierte la caja normalizada de una deteccion en un rectangulo de pixeles recortable, con
    // un pequeno margen y recortado a los limites de la imagen. Devuelve null si el rectangulo
    // resultante es degenerado (ancho o alto no positivos), por si acaso.
    private Rect toCropRect(Detection d, int imgW, int imgH) {
        float padX = d.w() * CROP_PADDING_FRACTION;
        float padY = d.h() * CROP_PADDING_FRACTION;
        float left = (d.cx() - d.w() / 2f) - padX;
        float top = (d.cy() - d.h() / 2f) - padY;
        float right = (d.cx() + d.w() / 2f) + padX;
        float bottom = (d.cy() + d.h() / 2f) + padY;

        int x = Math.max(0, Math.round(left * imgW));
        int y = Math.max(0, Math.round(top * imgH));
        int x2 = Math.min(imgW, Math.round(right * imgW));
        int y2 = Math.min(imgH, Math.round(bottom * imgH));

        int w = x2 - x;
        int h = y2 - y;
        if (w <= 0 || h <= 0) {
            return null;
        }
        return new Rect(x, y, w, h);
    }

    private OnnxTensor preprocess(Mat img) throws OrtException {
        var resized = new Mat();
        resize(img, resized, new Size(IMG_SIZE, IMG_SIZE));

        var rgb = new Mat();
        cvtColor(resized, rgb, COLOR_BGR2RGB);

        var normalized = new Mat();
        rgb.convertTo(normalized, opencv_core.CV_32F, 1.0 / 255.0, 0.0);

        var data = new float[1][3][IMG_SIZE][IMG_SIZE];
        var idx = (FloatIndexer) normalized.createIndexer();
        for (int y = 0; y < IMG_SIZE; y++) {
            for (int x = 0; x < IMG_SIZE; x++) {
                for (int c = 0; c < 3; c++) {
                    data[0][c][y][x] = (idx.get(y, x, c) - mean(c)) / std(c);
                }
            }
        }
        idx.release();

        return OnnxTensor.createTensor(env, data);
    }

    private static float mean(int c) { return switch (c) { case 0 -> 0.485f; case 1 -> 0.456f; default -> 0.406f; }; }
    private static float std(int c) { return switch (c) { case 0 -> 0.229f; case 1 -> 0.224f; default -> 0.225f; }; }

    private static float[] softmax(float[] logits) {
        var exp = new float[logits.length];
        float sum = 0;
        float max = logits[0];
        for (var v : logits) if (v > max) max = v;
        for (int i = 0; i < logits.length; i++) {
            exp[i] = (float) Math.exp(logits[i] - max);
            sum += exp[i];
        }
        for (int i = 0; i < exp.length; i++) {
            exp[i] /= sum;
        }
        return exp;
    }
}
