package com.mediexplain.backend.config;

import com.mediexplain.backend.service.DeletionService;
import com.mediexplain.backend.service.JobWorker;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name="mediexplain.worker-enabled", havingValue="true")
@RequiredArgsConstructor
public class WorkerConfig {
    private final JobWorker worker;
    private final DeletionService deletion;

    @Scheduled(fixedDelay=2000)
    void runJob() { worker.runNext(); }

    @Scheduled(fixedDelay=5000)
    void delete() { deletion.processNext(); }
}
