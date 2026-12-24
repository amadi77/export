package io.github.amadi77.export.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import io.github.amadi77.export.entity.ExportEntity;

import java.util.Optional;

@Repository
public interface ExportRepository extends JpaRepository<ExportEntity, Long>, JpaSpecificationExecutor<ExportEntity> {

    @Query("select e from ExportEntity e where e.fileName = :fileName")
    Optional<ExportEntity> findByFileName(@Param("fileName") String fileName);

    Page<ExportEntity> findAllByUserId(@Param("userId") String userId, Pageable pageable);
}
