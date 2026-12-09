package vn.edu.tlu.gims.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.tlu.gims.entity.*;
import vn.edu.tlu.gims.entity.enums.ApplicationStatus;
import vn.edu.tlu.gims.entity.enums.BatchStatus;
import vn.edu.tlu.gims.entity.enums.NotificationType;
import vn.edu.tlu.gims.entity.enums.TaskStatus;
import vn.edu.tlu.gims.repository.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DeadlineReminderScheduler {

    private static final Logger log = LoggerFactory.getLogger(DeadlineReminderScheduler.class);
    private static final DateTimeFormatter VN_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final InternshipBatchRepository batchRepository;
    private final StudentRepository studentRepository;
    private final ApplicationRepository applicationRepository;
    private final TaskRepository taskRepository;
    private final SubmissionRepository submissionRepository;
    private final NotificationService notificationService;

    public DeadlineReminderScheduler(
            InternshipBatchRepository batchRepository,
            StudentRepository studentRepository,
            ApplicationRepository applicationRepository,
            TaskRepository taskRepository,
            SubmissionRepository submissionRepository,
            NotificationService notificationService
    ) {
        this.batchRepository = batchRepository;
        this.studentRepository = studentRepository;
        this.applicationRepository = applicationRepository;
        this.taskRepository = taskRepository;
        this.submissionRepository = submissionRepository;
        this.notificationService = notificationService;
    }

    /**
     * Quét nhắc hạn đăng ký và hạn nộp nhiệm vụ vào 08:00 sáng mỗi ngày.
     */
    @Scheduled(cron = "0 0 8 * * *")
    @Transactional
    public void scheduledRemindDeadlines() {
        sendUpcomingDeadlineReminders();
    }

    /**
     * Quét ngay sau khi ứng dụng khởi động xong để đảm bảo thông báo nhắc hạn luôn kịp thời.
     */
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void onApplicationReady() {
        sendUpcomingDeadlineReminders();
    }

    @Transactional
    public int sendUpcomingDeadlineReminders() {
        LocalDate today = LocalDate.now();
        int sentCount = 0;

        // 1. Nhắc sinh viên chưa đăng ký khi đợt OPEN còn <= 3 ngày đến regEnd
        List<InternshipBatch> openBatches = batchRepository.findByStatus(BatchStatus.OPEN);
        for (InternshipBatch batch : openBatches) {
            if (batch.getRegEnd() == null) continue;
            long daysLeft = ChronoUnit.DAYS.between(today, batch.getRegEnd());
            if (daysLeft >= 0 && daysLeft <= 3) {
                Set<Long> registeredStudentIds = applicationRepository.findByBatchIdOrderByIdAsc(batch.getId()).stream()
                        .map(a -> a.getStudent().getId())
                        .collect(Collectors.toSet());
                String title = "Sắp hết hạn đăng ký đợt " + batch.getShortName();
                String message = "Hạn đăng ký vị trí thực tập là ngày " + batch.getRegEnd().format(VN_DATE)
                        + " (còn " + daysLeft + " ngày). Vui lòng hoàn tất đăng ký trước khi đợt đóng.";
                for (Student sv : studentRepository.findAllByOrderByIdAsc()) {
                    if (!registeredStudentIds.contains(sv.getId()) && sv.getUser() != null && sv.getUser().isActive()) {
                        if (notificationService.notifyIfNotExists(sv.getUser(), title, message, NotificationType.DEADLINE)) {
                            sentCount++;
                        }
                    }
                }
            }
        }

        // 2. Nhắc sinh viên APPROVED chưa nộp bài khi nhiệm vụ OPEN còn <= 2 ngày đến deadline
        List<Task> allTasks = taskRepository.findAll();
        for (Task task : allTasks) {
            if (task.getStatus() != TaskStatus.OPEN || task.getDeadline() == null) continue;
            long daysLeft = ChronoUnit.DAYS.between(today, task.getDeadline());
            if (daysLeft < 0 || daysLeft > 2) continue;

            List<Application> approvedApps = applicationRepository
                    .findByPositionCompanyIdAndBatchIdAndStatusOrderByIdAsc(
                            task.getCompany().getId(),
                            task.getBatch().getId(),
                            ApplicationStatus.APPROVED
                    ).stream()
                    .filter(a -> task.getPosition() == null || a.getPosition().getId().equals(task.getPosition().getId()))
                    .toList();

            String title = "Sắp đến hạn nộp: " + task.getTitle();
            String message = "Nhiệm vụ \"" + task.getTitle() + "\" tại " + task.getCompany().getShortName()
                    + " có hạn nộp ngày " + task.getDeadline().format(VN_DATE)
                    + (daysLeft == 0 ? " (hôm nay)." : " (còn " + daysLeft + " ngày).")
                    + " Vui lòng tải báo cáo lên hệ thống đúng hạn.";

            for (Application app : approvedApps) {
                Student sv = app.getStudent();
                boolean alreadySubmitted = submissionRepository
                        .findByTaskIdAndStudentId(task.getId(), sv.getId())
                        .isPresent();
                if (!alreadySubmitted && sv.getUser() != null && sv.getUser().isActive()) {
                    if (notificationService.notifyIfNotExists(sv.getUser(), title, message, NotificationType.DEADLINE)) {
                        sentCount++;
                    }
                }
            }
        }

        if (sentCount > 0) {
            log.info("DeadlineReminderScheduler sent {} deadline notification(s)", sentCount);
        }
        return sentCount;
    }
}
