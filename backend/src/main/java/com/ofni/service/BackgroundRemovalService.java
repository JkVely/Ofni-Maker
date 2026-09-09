package com.ofni.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import java.nio.file.Files;
import java.nio.file.Path;

import org.bytedeco.opencv.opencv_core.Size;
import static org.bytedeco.opencv.global.opencv_imgcodecs.IMREAD_UNCHANGED;
import static org.bytedeco.opencv.global.opencv_imgcodecs.imread;
import static org.bytedeco.opencv.global.opencv_imgcodecs.imwrite;
import static org.bytedeco.opencv.global.opencv_imgproc.resize;

@Service
public class BackgroundRemovalService {

    private final RestClient client;
    private final boolean enabled;
    private final int maxDimension;

    public BackgroundRemovalService(
        @Value("${app.withoutbg.base-url:http://localhost:5000}") String baseUrl,
        @Value("${app.withoutbg.enabled:false}") boolean enabled,
        @Value("${app.withoutbg.max-dimension:1024}") int maxDimension,
        @Value("${app.withoutbg.connect-timeout-ms:5000}") int connectTimeout,
        @Value("${app.withoutbg.read-timeout-ms:60000}") int readTimeout
    ) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);
        this.client = RestClient.builder()
            .baseUrl(baseUrl)
            .requestFactory(factory)
            .build();
        this.enabled = enabled;
        this.maxDimension = maxDimension;
    }

    public boolean removeBackground(Path sourcePath, Path destPath) {
        if (!enabled) return false;

        var optimized = downscaleIfNeeded(sourcePath);
        var payload = optimized != null ? optimized : sourcePath;

        try {
            var body = new LinkedMultiValueMap<String, Object>();
            body.add("file", new FileSystemResource(payload.toFile()));

            var response = client.post()
                .uri("/api/remove")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body)
                .retrieve()
                .body(byte[].class);

            if (response != null && response.length > 0) {
                Files.write(destPath, response);
                return true;
            }
            return false;
        } catch (Exception e) {
            return false;
        } finally {
            if (optimized != null) {
                try { Files.deleteIfExists(optimized); } catch (Exception ignored) {}
            }
        }
    }

    private Path downscaleIfNeeded(Path source) {
        try (var img = imread(source.toString(), IMREAD_UNCHANGED)) {
            if (img.empty()) return null;
            int longest = Math.max(img.cols(), img.rows());
            if (longest <= maxDimension) return null;

            double scale = (double) maxDimension / longest;
            var resized = new org.bytedeco.opencv.opencv_core.Mat();
            resize(img, resized,
                new Size(Math.round(img.cols() * (float) scale), Math.round(img.rows() * (float) scale)));

            var tmp = Files.createTempFile("rembg-", ".png");
            imwrite(tmp.toString(), resized);
            return tmp;
        } catch (Exception e) {
            return null;
        }
    }
}
