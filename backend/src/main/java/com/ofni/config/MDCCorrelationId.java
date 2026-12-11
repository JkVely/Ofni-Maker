package com.ofni.config;

public final class MDCCorrelationId {

    private static final ThreadLocal<String> correlationId = new ThreadLocal<>();

    private MDCCorrelationId() {}

    public static void set(String id) {
        correlationId.set(id);
    }

    public static String get() {
        return correlationId.get();
    }

    public static void clear() {
        correlationId.remove();
    }
}
