package com.library.scheduler;

import com.library.service.BorrowService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReservationCleanupScheduler {

    private final BorrowService borrowService;

    @Scheduled(cron = "0 0 * * * ?")
    public void cleanupExpiredReservations() {
        log.info("开始执行过期预约清理定时任务");
        try {
            borrowService.cleanupExpiredReservations();
            log.info("过期预约清理定时任务执行完成");
        } catch (Exception e) {
            log.error("过期预约清理定时任务执行失败", e);
        }
    }
}
