package com.example.jobposting.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.example.jobposting.dto.CreateJobPostingRequest;
import com.example.jobposting.dto.JobPostingResponse;
import com.example.jobposting.dto.UpdateJobPostingRequest;

public interface JobPostingService {

    JobPostingResponse create(CreateJobPostingRequest request);

    JobPostingResponse getById(String id);

    Page<JobPostingResponse> list(Pageable pageable);

    JobPostingResponse update(String id, UpdateJobPostingRequest request);

    void delete(String id);
}

