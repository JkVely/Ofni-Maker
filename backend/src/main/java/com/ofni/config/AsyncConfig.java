package com.ofni.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Configuración de ejecución asíncrona para tareas de IA (análisis de material, etc.)
 * sin bloquear el hilo principal de respuesta al cliente.
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    public AsyncConfig() {}
}
