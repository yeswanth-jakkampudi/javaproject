package com.panamamatrix.repository;

import com.panamamatrix.entity.InstrumentEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Spring Data JPA repository for {@link InstrumentEntity}.
 */
public interface InstrumentRepository extends JpaRepository<InstrumentEntity, UUID> {

    Page<InstrumentEntity> findBySymbolIgnoreCase(String symbol, Pageable pageable);
}
