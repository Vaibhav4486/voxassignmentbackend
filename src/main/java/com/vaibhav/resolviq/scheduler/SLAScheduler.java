package com.vaibhav.resolviq.scheduler;

import com.vaibhav.resolviq.service.TicketService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SLAScheduler {

    private final TicketService ticketService;

    // runs every 30 minutes
    @Scheduled(cron = "0 0/30 * * * *")
    public void checkSLABreaches() {
        log.info("SLA breach check started");
        ticketService.flagSLABreaches();
        log.info("SLA breach check complete");
    }
}
