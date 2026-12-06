package com.connor.stockreportgenerator.repository;

import com.connor.stockreportgenerator.model.AnnualReportMetadata;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface AnnualReportMetadataRepository
        extends JpaRepository<AnnualReportMetadata, UUID> {

}
