package com.ofni.config;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.web.servlet.handler.SimpleUrlHandlerMapping;
import org.springframework.web.servlet.resource.PathResourceResolver;
import org.springframework.web.servlet.resource.ResourceHttpRequestHandler;

import jakarta.servlet.http.HttpServletRequest;

@Configuration
public class WebConfig {

    private final UploadProperties uploadProperties;
    private final ApplicationContext applicationContext;

    public WebConfig(UploadProperties uploadProperties, ApplicationContext applicationContext) {
        this.uploadProperties = uploadProperties;
        this.applicationContext = applicationContext;
    }

    /**
     * Sirve /uploads/** desde el directorio de subidas.
     *
     * El handler por defecto deduce el Content-Type con MediaTypeFactory a partir de la
     * extension del archivo. Los archivos guardados pierden el punto de la extension
     * (sanitizeFilename convierte "foto.jpg" en "foto_jpg"), de modo que no se reconoce el
     * tipo y se responde application/octet-stream. Este handler recupera el Content-Type
     * real a partir del ultimo segmento de la extension, aceptando tanto "foto.jpg"
     * como "foto_jpg".
     */
    @Bean
    SimpleUrlHandlerMapping uploadsResourceMapping() {
        var base = Path.of(uploadProperties.getDirectory()).toAbsolutePath().normalize();
        var location = base.toUri().toString();

        var handler = new MimeAwareResourceHttpRequestHandler();
        handler.setApplicationContext(applicationContext);
        handler.setLocationValues(List.of(location));
        handler.setResourceResolvers(List.of(new PathResourceResolver()));
        try {
            handler.afterPropertiesSet();
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo inicializar el handler de /uploads/**", e);
        }

        var mapping = new SimpleUrlHandlerMapping();
        mapping.setOrder(Integer.MAX_VALUE - 2);
        mapping.setUrlMap(Map.of("/uploads/**", handler));
        return mapping;
    }

    static MediaType mediaTypeFor(String filename) {
        if (filename == null) {
            return null;
        }
        var lower = filename.toLowerCase(Locale.ROOT);
        var sep = Math.max(lower.lastIndexOf('.'), lower.lastIndexOf('_'));
        if (sep < 0 || sep == lower.length() - 1) {
            return null;
        }
        var ext = lower.substring(sep + 1);
        return switch (ext) {
            case "jpg", "jpeg" -> MediaType.IMAGE_JPEG;
            case "png" -> MediaType.IMAGE_PNG;
            case "gif" -> MediaType.IMAGE_GIF;
            case "webp" -> MediaType.parseMediaType("image/webp");
            default -> null;
        };
    }

    static final class MimeAwareResourceHttpRequestHandler extends ResourceHttpRequestHandler {
        @Override
        protected MediaType getMediaType(@NonNull HttpServletRequest request, @NonNull Resource resource) {
            var resolved = mediaTypeFor(resource.getFilename());
            return (resolved != null) ? resolved : super.getMediaType(request, resource);
        }
    }
}
