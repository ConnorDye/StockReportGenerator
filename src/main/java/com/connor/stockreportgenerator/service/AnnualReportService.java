package com.connor.stockreportgenerator.service;

import com.connor.stockreportgenerator.error.ReportNotFoundException;
import com.connor.stockreportgenerator.model.AnnualReportContent;
import com.connor.stockreportgenerator.model.AnnualReportMetadata;
import com.connor.stockreportgenerator.repository.AnnualReportContentRepository;
import com.connor.stockreportgenerator.repository.AnnualReportMetadataRepository;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Service
public class AnnualReportService {

    private final AnnualReportMetadataRepository metadataRepository;
    private final AnnualReportContentRepository contentRepository;

    public AnnualReportService(
            AnnualReportMetadataRepository metadataRepository,
            AnnualReportContentRepository contentRepository) {

        this.metadataRepository = metadataRepository;
        this.contentRepository = contentRepository;
    }

    public AnnualReportMetadata getAnnualReportById(UUID id) {
        return metadataRepository.findById(id)
                .orElseThrow(() -> new ReportNotFoundException(id));
    }

    public List<AnnualReportMetadata> getAnnualReportMetadataByIds(List<UUID> ids) {
        return metadataRepository.findAllById(ids);
    }

    public List<AnnualReportContent> getAnnualReportContentByIds(List<UUID> ids) {
        return contentRepository.findAllById(ids);
    }

    @Transactional
    public AnnualReportMetadata saveAnnualReport(MultipartFile file) {

        validatePdf(file);

        try {
            // 1. Persist metadata first so we have its generated UUID.
            AnnualReportMetadata metadata = new AnnualReportMetadata(
                    file.getOriginalFilename(),
                    file.getSize(),
                    null
            );

            metadata = metadataRepository.save(metadata);

            // 2. Persist PDF bytes using the same UUID.
            AnnualReportContent content = new AnnualReportContent(
                    metadata.getId(),
                    file.getBytes()
            );

            contentRepository.save(content);

            return metadata;

        } catch (IOException e) {
            throw new RuntimeException("Failed to read uploaded PDF", e);
        }
    }

    private void validatePdf(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("PDF file is required");
        }


        // Content type is useful as an initial check, but is not trustworthy
        // on its own. Validate the actual PDF content as well.
        if (!MediaType.APPLICATION_PDF_VALUE.equalsIgnoreCase(file.getContentType())) {
            throw new IllegalArgumentException("Only PDF files are supported");
        }

        try {
            byte[] header = file.getBytes();

            if (header.length < 5 ||
                    header[0] != '%' ||
                    header[1] != 'P' ||
                    header[2] != 'D' ||
                    header[3] != 'F' ||
                    header[4] != '-') {

                throw new IllegalArgumentException("Invalid PDF file");
            }

        } catch (IOException e) {
            throw new RuntimeException("Unable to validate uploaded PDF", e);
        }
    }
}
