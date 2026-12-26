package com.panamamatrix.repository;

import com.panamamatrix.entity.OptionInputEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Spring Data JPA repository for {@link OptionInputEntity}.
 */
public interface OptionInputRepository extends JpaRepository<OptionInputEntity, UUID> {

    Page<OptionInputEntity> findByBatchIdOrderByRowIndexAsc(UUID batchId, Pageable pageable);
}
