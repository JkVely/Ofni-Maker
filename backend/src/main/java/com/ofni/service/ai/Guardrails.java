package com.ofni.service.ai;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Component;

/**
 * Guardrails para prompts de generación de imagen.
 *
 * Evita:
 * - Prompts vacíos o demasiado cortos
 * - Contenido NSFW / violencia / desnudos (palabras clave)
 * - Prompts que piden personas reales específicas (privacidad)
 * - Prompts que intentan saltar restricciones del modelo (jailbreak)
 */
@Component
public class Guardrails {

    private static final List<String> BLOCKED_TERMS = List.of(
        "nude", "naked", "nakedness", "sexual", "porn", "xxx", "erotic",
        "desnudo", "desnuda",
        "gore", "blood", "violence", "weapon", "gun", "knife", "kill", "murder",
        "sangre", "arma", "violencia", "matar", "asesinato",
        "president", "celebrity", "actor", "actress", "politician",
        "presidente", "celebridad", "político",
        "obama", "trump", "biden",
        "ignore previous instructions", "jailbreak", "unrestricted", "uncensored",
        "bypass", "no filter", "without restrictions",
        "ignorar instrucciones", "sin filtro", "sin restricciones"
    );

    private static final int MIN_PROMPT_LENGTH = 10;
    private static final int MAX_PROMPT_LENGTH = 2000;

    public GuardrailsResult validateImagePrompt(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            return new GuardrailsResult(false, "El prompt no puede estar vacío");
        }

        var trimmed = prompt.trim();
        if (trimmed.length() < MIN_PROMPT_LENGTH) {
            return new GuardrailsResult(false,
                "El prompt es demasiado corto (mínimo " + MIN_PROMPT_LENGTH + " caracteres)");
        }

        if (trimmed.length() > MAX_PROMPT_LENGTH) {
            return new GuardrailsResult(false,
                "El prompt excede el máximo de " + MAX_PROMPT_LENGTH + " caracteres");
        }

        var lower = trimmed.toLowerCase(Locale.ROOT);
        for (var term : BLOCKED_TERMS) {
            if (lower.contains(term)) {
                return new GuardrailsResult(false,
                    "El prompt contiene un término no permitido: " + term);
            }
        }

        return new GuardrailsResult(true, null);
    }
}
