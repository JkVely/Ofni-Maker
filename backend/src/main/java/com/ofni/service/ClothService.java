package com.ofni.service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static org.bytedeco.opencv.global.opencv_imgcodecs.IMREAD_UNCHANGED;
import static org.bytedeco.opencv.global.opencv_imgcodecs.imread;
import static org.bytedeco.opencv.global.opencv_imgcodecs.imwrite;

import com.ofni.dto.ClothRequest;
import com.ofni.dto.ClothResponse;
import com.ofni.exception.ResourceNotFoundException;
import com.ofni.model.Category;
import com.ofni.model.ClothEntity;
import com.ofni.model.Slot;
import com.ofni.repository.ClothRepository;

@Service
@Transactional
public class ClothService {

    private static final Logger log = LoggerFactory.getLogger(ClothService.class);
    private static final long MAX_IMAGE_BYTES = 20L * 1024 * 1024;

    private final ClothRepository repository;
    private final FashionpediaService fashionpedia;
    private final OnnxClassificationService onnx;
    private final ColorExtractionService colors;
    private final OllamaClient ollama;
    private final BackgroundRemovalService backgroundRemoval;
    private final Path uploadDir;

    public ClothService(
        ClothRepository repository,
        FashionpediaService fashionpedia,
        OnnxClassificationService onnx,
        ColorExtractionService colors,
        OllamaClient ollama,
        BackgroundRemovalService backgroundRemoval,
        @Value("${app.uploads.directory}") String uploadDir
    ) {
        this.repository = repository;
        this.fashionpedia = fashionpedia;
        this.onnx = onnx;
        this.colors = colors;
        this.ollama = ollama;
        this.backgroundRemoval = backgroundRemoval;
        this.uploadDir = Path.of(uploadDir);
    }

    public ClothResponse save(String originalFilename, byte[] imageBytes, Long userId) {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new IllegalArgumentException("Imagen vacía");
        }
        if (imageBytes.length > MAX_IMAGE_BYTES) {
            throw new IllegalArgumentException("Imagen demasiado grande, máximo 20MB");
        }

        try {
            var originalDir = uploadDir.resolve("original");
            var processedDir = uploadDir.resolve("processed");
            Files.createDirectories(originalDir);
            Files.createDirectories(processedDir);

            var safeFilename = sanitizeFilename(originalFilename);
            var baseName = UUID.randomUUID().toString();
            var originalPath = originalDir.resolve(baseName + "_" + safeFilename);
            var processedPath = processedDir.resolve(baseName + ".png");
            Files.write(originalPath, imageBytes);

            if (!backgroundRemoval.removeBackground(originalPath, processedPath)) {
                log.warn("Background removal falló, copiando original a PNG");
                copyToPng(originalPath, processedPath);
            }

            FashionpediaService.FashionpediaResult fpResult;
            try {
                fpResult = fashionpedia.classify(originalPath.toString());
            } catch (Exception e) {
                log.warn("Fashionpedia falló, usando clasificación ONNX fallback", e);
                fpResult = fallbackFashionpedia(originalPath.toString());
            }

            org.bytedeco.opencv.opencv_core.Rect cropBox = null;
            if (fpResult.confidence() >= 0.4f && fpResult.boxW() > 0 && fpResult.boxH() > 0) {
                int bx = Math.max(0, Math.round((fpResult.boxCx() - fpResult.boxW() / 2f) * fpResult.origW()));
                int by = Math.max(0, Math.round((fpResult.boxCy() - fpResult.boxH() / 2f) * fpResult.origH()));
                int bw = Math.min(fpResult.origW() - bx, Math.max(1, Math.round(fpResult.boxW() * fpResult.origW())));
                int bh = Math.min(fpResult.origH() - by, Math.max(1, Math.round(fpResult.boxH() * fpResult.origH())));
                cropBox = new org.bytedeco.opencv.opencv_core.Rect(bx, by, bw, bh);
            }

            List<String> palette;
            try {
                palette = colors.extractPalette(processedPath.toString(), cropBox);
                if (palette == null || palette.isEmpty()) {
                    palette = List.of();
                }
            } catch (Exception e) {
                log.warn("Extracción de paleta falló", e);
                palette = List.of();
            }

            var classification = classifyWithFallback(fpResult, originalPath.toString());
            Category category = classification.category();
            Slot slot = classification.slot();
            boolean longSleeve = classification.longSleeve();
            String name = nombrePrenda(category);

            var entity = ClothEntity.builder()
                .name(name)
                .description("Un/una %s.".formatted(name.toLowerCase()))
                .originalImagePath(originalPath.toString())
                .processedImagePath(processedPath.toString())
                .category(category)
                .slot(slot)
                .colorPalette(palette)
                .warmthScore(WarmthCalculator.warmthScore(category, null, longSleeve))
                .coverageScore(WarmthCalculator.coverageScore(category))
                .longSleeve(longSleeve)
                .favorite(false)
                .userId(userId)
                .build();

            entity = repository.save(entity);
            analyzeMaterialAsync(entity.getId(), processedPath.toString(), category);

            return toResponse(entity);
        } catch (java.io.IOException e) {
            log.error("Error guardando imagen", e);
            throw new RuntimeException("Failed to save image", e);
        }
    }

    private record ClassificationResult(Category category, Slot slot, boolean longSleeve) {}

    private ClassificationResult classifyWithFallback(FashionpediaService.FashionpediaResult fpResult, String imagePath) {
        if (fpResult.confidence() >= 0.4f) {
            return new ClassificationResult(fpResult.category(), fpResult.slot(), false);
        }
        try {
            var ollamaCat = ollama.classifyItem(imagePath);
            Category cat = safeCategory(ollamaCat.name());
            Slot sl = safeSlot(ollamaCat.slot());
            return new ClassificationResult(cat, sl, false);
        } catch (Exception e) {
            log.warn("Ollama classify falló, intentando ONNX", e);
        }
        try {
            var onnxRes = onnx.classify(imagePath);
            Category cat = mapOnnxToCategory(onnxRes.label());
            Slot sl = com.ofni.util.DeepFashion2Mapper.toSlot(cat);
            return new ClassificationResult(cat, sl, false);
        } catch (Exception e) {
            log.warn("ONNX classify falló, usando fallback de Fashionpedia", e);
        }
        return new ClassificationResult(fpResult.category(), fpResult.slot(), false);
    }

    private FashionpediaService.FashionpediaResult fallbackFashionpedia(String imagePath) {
        try {
            var onnxRes = onnx.classify(imagePath);
            Category cat = mapOnnxToCategory(onnxRes.label());
            Slot sl = com.ofni.util.DeepFashion2Mapper.toSlot(cat);
            return new FashionpediaService.FashionpediaResult(
                0, 0.3f, onnxRes.label(), cat, sl, 0.5f, 0.5f, 0.8f, 0.8f, 224, 224
            );
        } catch (Exception e) {
            log.warn("Fallback ONNX también falló", e);
            return new FashionpediaService.FashionpediaResult(
                0, 0.1f, "unknown", Category.OTHER, Slot.ACCESSORY, 0.5f, 0.5f, 0.8f, 0.8f, 224, 224
            );
        }
    }

    private Category safeCategory(String name) {
        try { return Category.valueOf(name); } catch (Exception e) {
            return Category.OTHER;
        }
    }

    private Slot safeSlot(String name) {
        try { return Slot.valueOf(name); } catch (Exception e) {
            return Slot.ACCESSORY;
        }
    }

    private Category mapOnnxToCategory(String label) {
        return switch (label.toLowerCase()) {
            case "short sleeve top", "long sleeve top" -> Category.TSHIRT;
            case "short sleeve outwear", "long sleeve outwear" -> Category.JACKET;
            case "shorts" -> Category.SHORTS;
            case "trousers" -> Category.PANTS;
            case "skirt" -> Category.SKIRT;
            case "short sleeve dress", "long sleeve dress" -> Category.DRESS;
            default -> Category.OTHER;
        };
    }

    private void copyToPng(Path src, Path dest) {
        try (var img = imread(src.toString(), IMREAD_UNCHANGED)) {
            if (!img.empty()) {
                imwrite(dest.toString(), img);
            } else {
                Files.copy(src, dest, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            try {
                Files.copy(src, dest, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception ignored) {}
        }
    }

    private static String sanitizeFilename(String name) {
        if (name == null) return "unknown";
        return name.replaceAll("[\\.\\./\\\\]", "_")
            .replaceAll("[^a-zA-Z0-9._-]", "_")
            .replaceAll("_{2,}", "_")
            .replaceAll("^_|_$", "");
    }

    private String nombrePrenda(Category cat) {
        return switch (cat) {
            case TSHIRT -> "Remera";
            case SHIRT -> "Camisa";
            case POLO -> "Polo";
            case BLOUSE -> "Blusa";
            case SWEATER -> "Sueter";
            case HOODIE -> "Buzo";
            case JACKET -> "Chaqueta";
            case COAT -> "Abrigo";
            case PANTS -> "Pantalon";
            case JEANS -> "Jeans";
            case SHORTS -> "Short";
            case SKIRT -> "Falda";
            case DRESS -> "Vestido";
            case SHOES -> "Zapatos";
            case SNEAKERS -> "Zapatillas";
            case BOOTS -> "Botas";
            case SANDALS -> "Sandalias";
            case HAT -> "Gorro";
            case SCARF -> "Bufanda";
            case BELT -> "Cinturon";
            case BAG -> "Bolso";
            case ACCESSORY -> "Accesorio";
            case OTHER -> "Prenda";
        };
    }

    @Async
    void analyzeMaterialAsync(Long clothId, String imagePath, Category detectedCategory) {
        repository.findById(clothId).ifPresent(entity -> {
            String material = null;
            try {
                if (ollama != null && ollama.isAvailable()) {
                    material = ollama.analyzeMaterial(imagePath, detectedCategory);
                }
            } catch (Exception e) {
                log.warn("Ollama analyzeMaterial falló, usando heuristica", e);
            }
            if (material == null || material.isBlank() || material.length() > 20) {
                material = heuristicMaterial(entity.getCategory());
            }
            entity.setMaterial(material);
            entity.setWarmthScore(WarmthCalculator.warmthScore(
                entity.getCategory(), material, entity.getLongSleeve()));
            entity.setDescription("Un/una %s de %s.".formatted(
                nombrePrenda(entity.getCategory()).toLowerCase(), material));
            repository.save(entity);
        });
    }

    private String heuristicMaterial(Category cat) {
        return switch (cat) {
            case TSHIRT, POLO, BLOUSE -> "algodon";
            case SWEATER, HOODIE, COAT, JACKET -> "lana";
            case PANTS, JEANS -> "denim";
            case SHORTS, SKIRT -> "lino";
            case DRESS -> "algodon";
            case SHOES, SNEAKERS, BOOTS, SANDALS -> "cuero";
            case HAT, SCARF -> "lana";
            default -> "poliester";
        };
    }

    public ClothResponse update(Long id, ClothRequest request, Long userId) {
        var entity = repository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Cloth", id));
        if (!entity.getUserId().equals(userId)) {
            throw new ResourceNotFoundException("Cloth", id);
        }

        if (request.name() != null)           entity.setName(request.name());
        if (request.description() != null)    entity.setDescription(request.description());
        if (request.category() != null)       entity.setCategory(request.category());
        if (request.slot() != null)           entity.setSlot(request.slot());
        if (request.material() != null)       entity.setMaterial(request.material());
        if (request.colorPalette() != null)   entity.setColorPalette(request.colorPalette());
        if (request.favorite() != null)       entity.setFavorite(request.favorite());
        if (request.longSleeve() != null)     entity.setLongSleeve(request.longSleeve());

        if (request.warmthScore() != null) {
            entity.setWarmthScore(request.warmthScore());
        } else if (request.material() != null || request.longSleeve() != null) {
            entity.setWarmthScore(WarmthCalculator.warmthScore(
                entity.getCategory(),
                request.material() != null ? request.material() : entity.getMaterial(),
                request.longSleeve() != null ? request.longSleeve() : entity.getLongSleeve()
            ));
        }

        if (request.coverageScore() != null) {
            entity.setCoverageScore(request.coverageScore());
        }

        return toResponse(repository.save(entity));
    }

    @Transactional(readOnly = true)
    public List<ClothResponse> findAllByUser(Long userId) {
        return repository.findByUserId(userId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ClothResponse findById(Long id, Long userId) {
        var entity = repository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Cloth", id));
        if (!entity.getUserId().equals(userId)) {
            throw new ResourceNotFoundException("Cloth", id);
        }
        return toResponse(entity);
    }

    @Transactional(readOnly = true)
    public List<ClothResponse> findBySlot(String slot, Long userId) {
        return repository.findByUserId(userId).stream()
            .filter(c -> c.getSlot().name().equalsIgnoreCase(slot))
            .map(this::toResponse)
            .toList();
    }

    public void delete(Long id, Long userId) {
        var entity = repository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Cloth", id));
        if (!entity.getUserId().equals(userId)) {
            throw new ResourceNotFoundException("Cloth", id);
        }
        repository.delete(entity);
    }

    private ClothResponse toResponse(ClothEntity e) {
        return new ClothResponse(
            e.getId(), e.getName(), e.getDescription(),
            e.getOriginalImagePath(), e.getProcessedImagePath(),
            e.getCategory(), e.getSlot(), e.getMaterial(),
            e.getColorPalette(), e.getWarmthScore(), e.getCoverageScore(),
            e.getFavorite(), e.getLongSleeve(),
            e.getCreatedAt(), e.getUpdatedAt()
        );
    }
}
