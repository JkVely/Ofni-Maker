package com.ofni.repository;

import com.ofni.model.OutfitEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

@Repository
public interface OutfitRepository extends JpaRepository<OutfitEntity, Long> {

    @EntityGraph(attributePaths = {"items", "items.colorPalette"})
    Page<OutfitEntity> findByUserId(Long userId, Pageable pageable);

    @EntityGraph(attributePaths = {"items", "items.colorPalette"})
    Optional<OutfitEntity> findWithItemsById(Long id);

    @Query("SELECT o FROM OutfitEntity o WHERE :temp BETWEEN o.minTemperature AND o.maxTemperature")
    List<OutfitEntity> findByTemperatureRange(@Param("temp") Double temp);

    @EntityGraph(attributePaths = {"items", "items.colorPalette"})
    @Query("SELECT o FROM OutfitEntity o WHERE o.userId = :userId AND :temp BETWEEN o.minTemperature AND o.maxTemperature")
    List<OutfitEntity> findByUserIdAndTemperatureRange(@Param("userId") Long userId, @Param("temp") Double temp);
}
