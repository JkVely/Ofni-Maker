package com.ofni.service;

import com.ofni.model.Category;
import com.ofni.model.Slot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitarios de WarmthCalculator (lógica determinista, sin dependencias externas).
 */
@DisplayName("WarmthCalculator")
class WarmthCalculatorTest {

    @Test
    @DisplayName("Camisa de algodón manga corta → warmth 2")
    void shirtCottonShortSleeve() {
        var score = WarmthCalculator.warmthScore(Category.SHIRT, "algodón", false);
        assertEquals(2, score);
    }

    @Test
    @DisplayName("Abrigo de lana → warmth 5 (máximo)")
    void coatWool() {
        var score = WarmthCalculator.warmthScore(Category.COAT, "lana", true);
        assertEquals(5, score);
    }

    @Test
    @DisplayName("Remera de lino → warmth 1 (mínimo)")
    void tshirtLinen() {
        var score = WarmthCalculator.warmthScore(Category.TSHIRT, "lino", false);
        assertEquals(1, score);
    }

    @Test
    @DisplayName("TOP de algodón manga larga → +1 por manga larga")
    void topLongSleeveBonus() {
        var shortSleeve = WarmthCalculator.warmthScore(Category.TSHIRT, "algodón", false);
        var longSleeve = WarmthCalculator.warmthScore(Category.TSHIRT, "algodón", true);
        assertEquals(longSleeve, shortSleeve + 1);
    }

    @Test
    @DisplayName("Cobertura de abrigo → 4")
    void coatCoverage() {
        var score = WarmthCalculator.coverageScore(Category.COAT);
        assertEquals(4, score);
    }

    @Test
    @DisplayName("Cobertura de short → 2")
    void shortsCoverage() {
        var score = WarmthCalculator.coverageScore(Category.SHORTS);
        assertEquals(2, score);
    }

    @Test
    @DisplayName("Material nulo no rompe cálculos")
    void nullMaterial() {
        assertDoesNotThrow(() -> WarmthCalculator.warmthScore(Category.PANTS, null, false));
    }
}
