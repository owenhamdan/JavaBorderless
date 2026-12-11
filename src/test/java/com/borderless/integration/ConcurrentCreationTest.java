package com.borderless.integration;

import com.borderless.dto.CreateCandidateRequest;
import com.borderless.dto.CreateJobRequest;
import com.borderless.exception.DuplicateResourceException;
import com.borderless.persistence.CandidateProfileRepository;
import com.borderless.persistence.JobPostingRepository;
import com.borderless.service.CandidateService;
import com.borderless.service.JobService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class ConcurrentCreationTest {
    @Autowired private CandidateService candidates;
    @Autowired private CandidateProfileRepository candidateRecords;
    @Autowired private JobService jobs;
    @Autowired private JobPostingRepository jobRecords;

    @Test
    void concurrentCandidateCreationAcceptsOneAndRejectsOne() throws Exception {
        String name = "Concurrent Candidate";
        var request = new CreateCandidateRequest(name, "ES", null, null, null);
        try {
            assertOneConflict(() -> candidates.create(request));
        } finally {
            candidateRecords.findByFullName(name).ifPresent(candidateRecords::delete);
        }
    }

    @Test
    void concurrentJobCreationAcceptsOneAndRejectsOne() throws Exception {
        String title = "Concurrent Job";
        var request = new CreateJobRequest(title, "Example Employer", "ES", true, null);
        try {
            assertOneConflict(() -> jobs.create(request));
        } finally {
            jobRecords.findByTitle(title).ifPresent(jobRecords::delete);
        }
    }

    private static void assertOneConflict(Runnable create) throws Exception {
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var results = List.of(
                    pool.submit(() -> tryCreate(ready, start, create)),
                    pool.submit(() -> tryCreate(ready, start, create)));
            start.countDown();
            assertEquals(Set.of("created", "duplicate"), Set.copyOf(List.of(
                    results.get(0).get(10, TimeUnit.SECONDS),
                    results.get(1).get(10, TimeUnit.SECONDS))));
        }
    }

    private static String tryCreate(CountDownLatch ready, CountDownLatch start, Runnable create)
            throws InterruptedException {
        ready.countDown();
        if (!ready.await(5, TimeUnit.SECONDS) || !start.await(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Concurrent test did not start in time");
        }
        try {
            create.run();
            return "created";
        } catch (DuplicateResourceException expected) {
            return "duplicate";
        }
    }
}
