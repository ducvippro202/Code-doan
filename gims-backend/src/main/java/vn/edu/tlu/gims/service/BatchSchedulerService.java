package vn.edu.tlu.gims.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.tlu.gims.entity.InternshipBatch;
import vn.edu.tlu.gims.entity.enums.BatchStatus;
import vn.edu.tlu.gims.repository.InternshipBatchRepository;

import java.time.LocalDate;
import java.util.List;

@Service
public class BatchSchedulerService {

    private static final Logger log = LoggerFactory.getLogger(BatchSchedulerService.class);

    private final InternshipBatchRepository batchRepository;

    public BatchSchedulerService(InternshipBatchRepository batchRepository) {
        this.batchRepository = batchRepository;
    }

    /**
     * Tự động kiểm tra và đóng các đợt đăng ký đã quá hạn mỗi ngày lúc 00:05.
     */
    @Scheduled(cron = "0 5 0 * * *")
    @Transactional
    public void scheduledAutoCloseExpiredBatches() {
        autoCloseExpiredBatches();
    }

    /**
     * Chạy ngay khi ứng dụng khởi động xong để đóng các đợt quá hạn trong thời gian máy chủ tắt.
     */
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void onApplicationReady() {
        autoCloseExpiredBatches();
    }

    @Transactional
    public int autoCloseExpiredBatches() {
        LocalDate today = LocalDate.now();
        List<InternshipBatch> openBatches = batchRepository.findByStatus(BatchStatus.OPEN);
        int closedCount = 0;

        for (InternshipBatch batch : openBatches) {
            if (batch.getRegEnd() != null && batch.getRegEnd().isBefore(today)) {
                batch.setStatus(BatchStatus.CLOSED);
                batchRepository.save(batch);
                closedCount++;
                log.info("Đã tự động đóng đợt đăng ký hết hạn: id={}, shortName={}, regEnd={}",
                        batch.getId(), batch.getShortName(), batch.getRegEnd());
            }
        }
        return closedCount;
    }
}
