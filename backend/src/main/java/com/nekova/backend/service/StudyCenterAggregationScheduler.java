package com.nekova.backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class StudyCenterAggregationScheduler {

    private final StudyCenterAggregationService aggregationService;

    @Scheduled(fixedDelayString = "${study-center.aggregation.fixed-delay-ms:300000}")
    public void runAggregation() {
        StudyCenterAggregationService.AggregationResult result = aggregationService.aggregateOnce();
        if (result.endId() > 0 || result.upsertedRows() > 0 || result.deletedRows() > 0) {
            log.info("Study center aggregation finished: startId={}, endId={}, upserted={}, deleted={}, hasMore={}",
                    result.startId(), result.endId(), result.upsertedRows(), result.deletedRows(), result.hasMore());
        }
    }
}

