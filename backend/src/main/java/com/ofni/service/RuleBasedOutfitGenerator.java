package com.ofni.service;

import com.ofni.model.Category;
import com.ofni.model.ClothEntity;
import com.ofni.model.Occasion;
import com.ofni.model.Slot;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class RuleBasedOutfitGenerator {

    public record RuleOutfit(List<ClothEntity> items, String name) {}

    public RuleOutfit generate(List<ClothEntity> candidates, double temperature, Occasion occasion) {
        var filtered = filterByOccasion(candidates, occasion);
        var remaining = new ArrayList<>(filtered);
        var picked = new ArrayList<ClothEntity>();

        var top = pick(remaining, c -> c.getSlot() == Slot.TOP && c.getCategory() != Category.DRESS, warmthOk(temperature));
        var dress = pick(remaining, c -> c.getCategory() == Category.DRESS, warmthOk(temperature));

        if (top != null && dress == null) {
            picked.add(top);
            remaining.remove(top);
            var bottom = pick(remaining, c -> c.getSlot() == Slot.BOTTOM, warmthOk(temperature));
            if (bottom != null) picked.add(bottom);
        } else if (dress != null) {
            picked.add(dress);
            remaining.remove(dress);
        } else {
            throw new IllegalStateException("No hay prenda TOP ni DRESS disponible");
        }

        var footwear = pick(remaining, c -> c.getSlot() == Slot.FOOTWEAR, warmthOk(temperature));
        if (footwear == null) {
            throw new IllegalStateException("No hay FOOTWEAR disponible");
        }
        picked.add(footwear);

        if (temperature < 12) {
            var outer = pick(remaining, c -> c.getSlot() == Slot.OUTERWEAR, warmthOk(temperature));
            if (outer != null) picked.add(outer);
        }

        String name = "Outfit reglas " + (top != null ? top.getName() : picked.get(0).getName());
        if (occasion != null) name += " · " + occasion.name();
        return new RuleOutfit(picked, name);
    }

    public RuleOutfit generate(List<ClothEntity> candidates, double temperature) {
        return generate(candidates, temperature, null);
    }

    private List<ClothEntity> filterByOccasion(List<ClothEntity> candidates, Occasion occasion) {
        if (occasion == null) return candidates;
        return candidates.stream().filter(c -> occasionCompatible(c, occasion)).toList();
    }

    private boolean occasionCompatible(ClothEntity c, Occasion occ) {
        return switch (occ) {
            case FORMAL -> c.getCategory() != Category.SNEAKERS && c.getCategory() != Category.SHORTS && c.getCategory() != Category.SANDALS;
            case SPORT -> c.getCategory() == Category.SNEAKERS || c.getCategory() == Category.TSHIRT || c.getCategory() == Category.SHORTS || c.getCategory() == Category.JEANS;
            case BEACH -> c.getCategory() == Category.SHORTS || c.getCategory() == Category.SANDALS || c.getCategory() == Category.DRESS;
            case PARTY -> true;
            default -> true;
        };
    }

    private java.util.function.Predicate<ClothEntity> warmthOk(double temp) {
        int minWarmth = 1;
        int maxWarmth = 5;
        if (temp >= 25)      { minWarmth = 1; maxWarmth = 2; }
        else if (temp >= 15) { minWarmth = 2; maxWarmth = 3; }
        else if (temp >= 10) { minWarmth = 3; maxWarmth = 4; }
        else                 { minWarmth = 4; maxWarmth = 5; }

        final int lo = minWarmth, hi = maxWarmth;
        return c -> c.getWarmthScore() == null || (c.getWarmthScore() >= lo && c.getWarmthScore() <= hi + 1);
    }

    private ClothEntity pick(List<ClothEntity> pool, java.util.function.Predicate<ClothEntity> slotFilter, java.util.function.Predicate<ClothEntity> warmthFilter) {
        var eligible = pool.stream()
            .filter(slotFilter)
            .filter(warmthFilter)
            .sorted(Comparator
                .comparing((ClothEntity c) -> !Boolean.TRUE.equals(c.getFavorite()))
                .thenComparing(Comparator.comparing(ClothEntity::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder()))))
            .toList();
        return eligible.isEmpty() ? pool.stream().filter(slotFilter).findFirst().orElse(null) : eligible.get(0);
    }
}
