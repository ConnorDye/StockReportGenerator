package com.connor.stockreportgenerator.controller;

import com.connor.stockreportgenerator.dto.JobAcceptedResponse;
import com.connor.stockreportgenerator.dto.ValueMetricReportJobResponse;
import com.connor.stockreportgenerator.dto.ValueMetricReportRequest;
import com.connor.stockreportgenerator.error.JobNotFoundException;
import com.connor.stockreportgenerator.messaging.ValueMetricJobAfterCommitListener;
import com.connor.stockreportgenerator.model.AnnualReportMetadata;
import com.connor.stockreportgenerator.model.ValueMetricReportJob;
import com.connor.stockreportgenerator.model.ValueMetricReportType;
import com.connor.stockreportgenerator.repository.ValueMetricReportJobRepository;
import com.connor.stockreportgenerator.service.AnnualReportService;
import com.connor.stockreportgenerator.service.ValueMetricReportJobService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/v1/value-metric-reports")
public class ValueMetricReportController {
    private final AnnualReportService annualReportService;
    private final ValueMetricJobAfterCommitListener publisher;
    private final ValueMetricReportJobService jobs;

    public ValueMetricReportController(AnnualReportService  annualReportService, ValueMetricJobAfterCommitListener publisher, ValueMetricReportJobRepository valueMetricReportJobRepository, ValueMetricReportJobService jobs) {
        this.annualReportService =  annualReportService;
        this.publisher = publisher;
        this.jobs = jobs;
    }

    /**
     * 1) accepts a set of annual report identifiers, 2) validates metadata for annual reports, 3) queues message 4. returns 202 response
     * The Location header points at the status endpoint.
     */
    @PostMapping
    public ResponseEntity<JobAcceptedResponse> submit(
            @RequestParam(defaultValue = "SUMMARY") ValueMetricReportType reportType,
            @RequestBody ValueMetricReportRequest request) {

        List<AnnualReportMetadata> found = annualReportService.getAnnualReportsByIds(request.reportIdentifiers());
        if (found.isEmpty() || found.size() != request.reportIdentifiers().size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Annual reports not found for report generation.");
        }

        ValueMetricReportJob job = jobs.save(
                new ValueMetricReportJob(reportType, "jwtSubject", request.reportIdentifiers()));

//        publisher.publish(new ValueMetricReportJobMessage(
//                job.getJobIdentifier(), request.reportIdentifiers(), reportType, "jwtSubject", job.getCreatedAt()));

        URI statusUri = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/jobs/{id}")
                .buildAndExpand(job.getJobIdentifier())
                .toUri();

        return ResponseEntity.accepted()
                .location(statusUri)
                .body(new JobAcceptedResponse(job.getJobIdentifier()));
    }


    @GetMapping("/{id}")
    public ValueMetricReportJobResponse valueMetricReportStatus(@PathVariable UUID id) {
        return jobs.findById(id)
                .map(ValueMetricReportJobResponse::from)
                .orElseThrow(() -> new JobNotFoundException(id));
    }
}
