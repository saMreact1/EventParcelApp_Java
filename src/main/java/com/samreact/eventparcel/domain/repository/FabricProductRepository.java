package com.samreact.eventparcel.domain.repository;

import com.samreact.eventparcel.domain.entity.FabricProduct;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FabricProductRepository extends JpaRepository<FabricProduct, Long> {

    List<FabricProduct> findByEventId(Long eventId);

    List<FabricProduct> findByEventIdAndAvailableQuantityGreaterThan(Long eventId, Integer quantity);

    Page<FabricProduct> findByEventId(Long eventId, Pageable pageable);

    Optional<FabricProduct> findByEventIdAndId(Long eventId, Long productId);

    long countByEventId(Long eventId);

    @Query("SELECT p FROM FabricProduct p WHERE p.event.id = :eventId AND (LOWER(p.name) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(p.color) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<FabricProduct> searchByEventId(@Param("eventId") Long eventId, @Param("query") String query, Pageable pageable);
}
