package com.example.jobposting.mapper;

import com.example.jobposting.domain.JobPosting;
import com.example.jobposting.domain.JobStatus;
import com.example.jobposting.dto.CreateJobPostingRequest;
import com.example.jobposting.dto.JobPostingResponse;
import com.example.jobposting.dto.UpdateJobPostingRequest;

public final class JobPostingMapper {

    private JobPostingMapper() {
    }

    public static JobPosting fromCreateRequest(CreateJobPostingRequest request) {
        return JobPosting.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .companyName(request.getCompanyName())
                .location(request.getLocation())
                .employmentType(request.getEmploymentType())
                .salaryMin(request.getSalaryMin())
                .salaryMax(request.getSalaryMax())
                .currency(request.getCurrency())
                .tags(request.getTags())
                .status(JobStatus.DRAFT)
                .build();
    }

    public static void applyUpdate(JobPosting jobPosting, UpdateJobPostingRequest request) {
        jobPosting.setTitle(request.getTitle());
        jobPosting.setDescription(request.getDescription());
        jobPosting.setCompanyName(request.getCompanyName());
        jobPosting.setLocation(request.getLocation());
        jobPosting.setEmploymentType(request.getEmploymentType());
        jobPosting.setSalaryMin(request.getSalaryMin());
        jobPosting.setSalaryMax(request.getSalaryMax());
        jobPosting.setCurrency(request.getCurrency());
        jobPosting.setTags(request.getTags());
        jobPosting.setStatus(request.getStatus());
        jobPosting.setVersion(request.getVersion());
    }

    public static JobPostingResponse toResponse(JobPosting jobPosting) {
        JobPostingResponse response = new JobPostingResponse();
        response.setId(jobPosting.getId());
        response.setTitle(jobPosting.getTitle());
        response.setDescription(jobPosting.getDescription());
        response.setCompanyName(jobPosting.getCompanyName());
        response.setLocation(jobPosting.getLocation());
        response.setEmploymentType(jobPosting.getEmploymentType());
        response.setSalaryMin(jobPosting.getSalaryMin());
        response.setSalaryMax(jobPosting.getSalaryMax());
        response.setCurrency(jobPosting.getCurrency());
        response.setTags(jobPosting.getTags());
        response.setStatus(jobPosting.getStatus());
        response.setCreatedAt(jobPosting.getCreatedAt());
        response.setUpdatedAt(jobPosting.getUpdatedAt());
        response.setVersion(jobPosting.getVersion());
        return response;
    }
}

