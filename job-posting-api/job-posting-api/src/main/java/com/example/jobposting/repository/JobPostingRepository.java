package com.example.jobposting.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import com.example.jobposting.domain.JobPosting;

@Repository
public interface JobPostingRepository extends MongoRepository<JobPosting, String> {
}

