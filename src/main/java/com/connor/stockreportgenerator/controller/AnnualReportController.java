package com.connor.stockreportgenerator.controller;

import com.connor.stockreportgenerator.dto.AnnualReportResponse;
import com.connor.stockreportgenerator.model.AnnualReportMetadata;
import com.connor.stockreportgenerator.service.AnnualReportService;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/v1/annual-reports")
public class AnnualReportController {

    private final AnnualReportService annualReportService;

    public AnnualReportController(AnnualReportService annualReportService) {
        this.annualReportService = annualReportService;
    }

    /**
     * 1. Accepts an annual report PDF.
     * 2. Persists the metadata and PDF content.
     * 3. Returns HTTP 201 Created.
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AnnualReportResponse> saveReport(
            @RequestPart("file") MultipartFile file) {

        AnnualReportMetadata metadata =
                annualReportService.saveAnnualReport(file);

        URI resourceUri = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(metadata.getId())
                .toUri();

        AnnualReportResponse response =
                AnnualReportResponse.from(
                        metadata.getId(),
                        metadata.getCreatedAt()
                );

        return ResponseEntity.created(resourceUri)
                .body(response);
    }
}