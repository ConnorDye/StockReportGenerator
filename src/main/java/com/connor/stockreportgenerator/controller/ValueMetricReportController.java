package com.connor.stockreportgenerator.controller;

import com.connor.stockreportgenerator.dto.ValueMetricJobAcceptedResponse;
import com.connor.stockreportgenerator.dto.ValueMetricReportJobResponse;
import com.connor.stockreportgenerator.dto.ValueMetricReportRequest;
import com.connor.stockreportgenerator.error.InvalidCIKException;
import com.connor.stockreportgenerator.error.JobNotFoundException;
import com.connor.stockreportgenerator.model.AnnualReportMetadata;
import com.connor.stockreportgenerator.model.ValueMetricReportJob;
import com.connor.stockreportgenerator.model.ValueMetricReportType;
import com.connor.stockreportgenerator.repository.ValueMetricReportJobRepository;
import com.connor.stockreportgenerator.service.AnnualReportService;
import com.connor.stockreportgenerator.service.ValueMetricJobAfterCommitListener;
import com.connor.stockreportgenerator.service.ValueMetricReportJobService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/v1/value-metric-reports")
public class ValueMetricReportController {
    private static final int MAX_CIK_LENGTH = 10;
    private final ValueMetricReportJobService jobs;

    public ValueMetricReportController(AnnualReportService  annualReportService, ValueMetricJobAfterCommitListener publisher, ValueMetricReportJobRepository valueMetricReportJobRepository, ValueMetricReportJobService jobs) {
        this.jobs = jobs;
    }

    /**
     * 1) accepts a set of annual report identifiers, 2) validates metadata for annual reports, 3) queues message 4. returns 202 response
     * The Location header points at the status endpoint.
     */
    @PostMapping
    public ResponseEntity<ValueMetricJobAcceptedResponse> submit(
            @RequestParam(defaultValue = "SUMMARY") ValueMetricReportType reportType,
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody ValueMetricReportRequest request) {

        if(request.CIK() == null || request.CIK().isEmpty() || request.CIK().length() != MAX_CIK_LENGTH) {
            throw new InvalidCIKException("Invalid CIK format. CIK must be 10 characters long and padded with zeroes for CIK that are less than the length of 10.");
        }

        ValueMetricReportJob job = jobs.save(
                new ValueMetricReportJob(reportType, jwt.getSubject(), request.CIK()));


        URI statusUri = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/jobs/{id}")
                .buildAndExpand(job.getJobIdentifier())
                .toUri();

        return ResponseEntity.accepted()
                .location(statusUri)
                .body(new ValueMetricJobAcceptedResponse(job.getJobIdentifier()));
    }


    @GetMapping("/status/{id}")
    public ValueMetricReportJobResponse valueMetricReportStatus(@PathVariable UUID id) {
        return jobs.findById(id)
                .map(ValueMetricReportJobResponse::from)
                .orElseThrow(() -> new JobNotFoundException(id));
    }


}
