package com.example.jobposting.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.jobposting.dto.CreateJobPostingRequest;
import com.example.jobposting.dto.JobPostingResponse;
import com.example.jobposting.dto.UpdateJobPostingRequest;
import com.example.jobposting.service.JobPostingService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/job-postings")
@Tag(name = "Job Postings", description = "Job posting management APIs")
public class JobPostingController {

    private final JobPostingService jobPostingService;

    public JobPostingController(JobPostingService jobPostingService) {
        this.jobPostingService = jobPostingService;
    }

    @PostMapping
    @Operation(
        summary = "Create a new job posting",
        description = "Creates a new job posting in DRAFT status. All required fields must be provided."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "201",
            description = "Job posting created successfully",
            content = @Content(schema = @Schema(implementation = JobPostingResponse.class))
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid input - validation failed"
        )
    })
    public ResponseEntity<JobPostingResponse> create(
            @Valid @RequestBody CreateJobPostingRequest request) {
        JobPostingResponse response = jobPostingService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    @Operation(
        summary = "Get job posting by ID",
        description = "Retrieves a single job posting by its unique identifier"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Job posting found",
            content = @Content(schema = @Schema(implementation = JobPostingResponse.class))
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Job posting not found"
        )
    })
    public ResponseEntity<JobPostingResponse> getById(
            @Parameter(description = "Job posting ID", required = true)
            @PathVariable String id) {
        JobPostingResponse response = jobPostingService.getById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    @Operation(
        summary = "List all job postings",
        description = "Retrieves a paginated list of all job postings"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Successfully retrieved list of job postings"
        )
    })
    public ResponseEntity<Page<JobPostingResponse>> list(
            @Parameter(description = "Page number (0-indexed)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size", example = "20")
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<JobPostingResponse> responses = jobPostingService.list(pageable);
        return ResponseEntity.ok(responses);
    }

    @PutMapping("/{id}")
    @Operation(
        summary = "Update a job posting",
        description = "Updates an existing job posting. Requires the current version number for optimistic locking."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Job posting updated successfully",
            content = @Content(schema = @Schema(implementation = JobPostingResponse.class))
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid input - validation failed"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Job posting not found"
        ),
        @ApiResponse(
            responseCode = "409",
            description = "Concurrent update conflict - version mismatch"
        )
    })
    public ResponseEntity<JobPostingResponse> update(
            @Parameter(description = "Job posting ID", required = true)
            @PathVariable String id,
            @Valid @RequestBody UpdateJobPostingRequest request) {
        JobPostingResponse response = jobPostingService.update(id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @Operation(
        summary = "Delete a job posting",
        description = "Permanently deletes a job posting by its ID"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "204",
            description = "Job posting deleted successfully"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Job posting not found"
        )
    })
    public ResponseEntity<Void> delete(
            @Parameter(description = "Job posting ID", required = true)
            @PathVariable String id) {
        jobPostingService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

