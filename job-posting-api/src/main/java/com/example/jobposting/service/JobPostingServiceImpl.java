package com.example.jobposting.service;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.jobposting.domain.JobPosting;
import com.example.jobposting.dto.CreateJobPostingRequest;
import com.example.jobposting.dto.JobPostingResponse;
import com.example.jobposting.dto.UpdateJobPostingRequest;
import com.example.jobposting.exception.ConcurrentUpdateException;
import com.example.jobposting.exception.JobNotFoundException;
import com.example.jobposting.mapper.JobPostingMapper;
import com.example.jobposting.repository.JobPostingRepository;

@Service
public class JobPostingServiceImpl implements JobPostingService {

    private final JobPostingRepository repository;

    public JobPostingServiceImpl(JobPostingRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public JobPostingResponse create(CreateJobPostingRequest request) {
        JobPosting jobPosting = JobPostingMapper.fromCreateRequest(request);
        JobPosting saved = repository.save(jobPosting);
        return JobPostingMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public JobPostingResponse getById(String id) {
        JobPosting job = repository.findById(id).orElseThrow(() -> new JobNotFoundException(id));
        return JobPostingMapper.toResponse(job);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<JobPostingResponse> list(Pageable pageable) {
        return repository.findAll(pageable).map(JobPostingMapper::toResponse);
    }

    @Override
    @Transactional
    public JobPostingResponse update(String id, UpdateJobPostingRequest request) {
        JobPosting existing = repository.findById(id).orElseThrow(() -> new JobNotFoundException(id));

        // Apply requested changes, including client-supplied version for optimistic locking.
        JobPostingMapper.applyUpdate(existing, request);

        try {
            JobPosting updated = repository.save(existing);
            return JobPostingMapper.toResponse(updated);
        } catch (OptimisticLockingFailureException e) {
            throw new ConcurrentUpdateException(
                    "Job posting " + id + " was modified by another request. Please refresh and retry.");
        }
    }

    @Override
    @Transactional
    public void delete(String id) {
        if (!repository.existsById(id)) {
            throw new JobNotFoundException(id);
        }
        repository.deleteById(id);
    }
}

