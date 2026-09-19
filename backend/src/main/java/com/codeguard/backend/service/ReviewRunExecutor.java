package com.codeguard.backend.service;

import java.util.List;
import java.util.concurrent.ExecutorService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.codeguard.backend.model.ReviewRun;
import com.codeguard.backend.orchestration.model.ChangedFile;
import com.codeguard.backend.orchestration.model.ReviewResult;
import com.codeguard.backend.orchestration.model.ReviewResult.ReviewStatus;
import com.codeguard.backend.orchestration.service.ReviewGraphService;

@Service
public class ReviewRunExecutor {

    private static final Logger log = LoggerFactory.getLogger(ReviewRunExecutor.class);

    private final ExecutorService reviewExecutor;
    private final ReviewGraphService reviewGraphService;
    private final ReviewRunService reviewRunService;

    public ReviewRunExecutor(@Qualifier("reviewExecutor") ExecutorService reviewExecutor,
            ReviewGraphService reviewGraphService, ReviewRunService reviewRunService) {
        this.reviewExecutor = reviewExecutor;
        this.reviewGraphService = reviewGraphService;
        this.reviewRunService = reviewRunService;
    }

    public void enqueue(ReviewRun reviewRun, List<ChangedFile> changedFiles) {

        reviewExecutor.submit(() -> execute(reviewRun, changedFiles));

    }

    private void execute(ReviewRun reviewRun, List<ChangedFile> changedFiles) {

        try {
            log.info("Started Asynchronous Review Graph Execution for Review Run {}.",
                    reviewRun.getReviewRunId());

            ReviewResult reviewResult = reviewGraphService.startReview(reviewRun, changedFiles);

            ReviewStatus reviewStatus = reviewResult.getReviewStatus();

            if (reviewStatus == ReviewStatus.FAILED) {

                log.error(
                        "Review Graph failed for ReviewRun {}. Reason: {}",
                        reviewRun.getReviewRunId(),
                        reviewResult.getSummary());
                return;

            } else if (reviewStatus == ReviewStatus.PARTIALLY_COMPLETED) {

                log.warn(
                        "Review Graph partially completed for Review Run {}. Summary: {}",
                        reviewRun.getReviewRunId(),
                        reviewResult.getSummary());
                return;

            } else {

                log.info(
                        "Review Graph completed successfully for ReviewRun {}. {} findings",
                        reviewRun.getReviewRunId(),
                        reviewResult.getFindings().size());
            }

            log.info("Completed Asynchronous Review Graph Execution for Review Run {}.",
                    reviewRun.getReviewRunId());

        } catch (Exception e) {

            log.error(
                    "Asynchronous Review Graph Execution failed for Review Run {}.",
                    reviewRun.getReviewRunId());

            reviewRunService.markFailed(reviewRun);
        }
    }
}
