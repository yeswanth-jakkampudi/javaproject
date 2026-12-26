package com.panamamatrix.repository;

import com.panamamatrix.entity.FinancialInstrument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Spring Data JPA repository for {@link FinancialInstrument}.
 */
public interface FinancialInstrumentRepository extends JpaRepository<FinancialInstrument, UUID> {

    Page<FinancialInstrument> findBySymbolIgnoreCase(String symbol, Pageable pageable);
}
