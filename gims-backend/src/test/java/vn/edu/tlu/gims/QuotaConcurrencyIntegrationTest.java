package vn.edu.tlu.gims;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.tlu.gims.entity.*;
import vn.edu.tlu.gims.entity.enums.*;
import vn.edu.tlu.gims.exception.BusinessException;
import vn.edu.tlu.gims.repository.*;
import vn.edu.tlu.gims.service.ApplicationService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Kiểm thử đa luồng thực (không đặt @Transactional cấp lớp) để xác nhận
 * @Lock(PESSIMISTIC_WRITE) ngăn vượt chỉ tiêu khi 2 luồng duyệt đồng thời.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class QuotaConcurrencyIntegrationTest {

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private MajorRepository majorRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private InternshipBatchRepository batchRepository;

    @Autowired
    private InternshipPositionRepository positionRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void testConcurrentApproveCannotExceedPositionQuota() throws Exception {
        record Fixture(Long companyUserId, Long batchId, Long positionId,
                       Long app1Id, Long app2Id, Long user1Id, Long user2Id) {}

        Fixture fx = transactionTemplate.execute(status -> {
            Company company = companyRepository.findById(1L).orElseThrow();
            Major major = majorRepository.findById(1L).orElseThrow();

            InternshipBatch closedBatch = new InternshipBatch();
            closedBatch.setName("Đợt kiểm thử đồng thời");
            closedBatch.setShortName("HK RaceTest");
            closedBatch.setRegStart(LocalDate.now().minusDays(20));
            closedBatch.setRegEnd(LocalDate.now().minusDays(5));
            closedBatch.setInternStart(LocalDate.now());
            closedBatch.setInternEnd(LocalDate.now().plusMonths(3));
            closedBatch.setStatus(BatchStatus.CLOSED);
            closedBatch = batchRepository.saveAndFlush(closedBatch);

            InternshipPosition pos = new InternshipPosition();
            pos.setCompany(company);
            pos.setBatch(closedBatch);
            pos.setMajor(major);
            pos.setTitle("Vị trí chỉ tiêu 1 (Race Condition Test)");
            pos.setFieldName("Thiết kế thủy lợi");
            pos.setLocation("Hà Nội");
            pos.setDuration("3 tháng");
            pos.setQuota(1);
            pos.setStatus(PositionStatus.APPROVED);
            pos = positionRepository.saveAndFlush(pos);

            String hash = passwordEncoder.encode("sinhvien123");
            User u1 = userRepository.saveAndFlush(new User("racetest_sv1", hash, "SV Race 1", "r1@tlu.edu.vn", Role.SINHVIEN));
            User u2 = userRepository.saveAndFlush(new User("racetest_sv2", hash, "SV Race 2", "r2@tlu.edu.vn", Role.SINHVIEN));

            Student s1 = new Student();
            s1.setUser(u1);
            s1.setStudentCode("2051999001");
            s1.setMajor(major);
            s1.setGpa(new BigDecimal("3.20"));
            s1.setInternStatus(InternStatus.NOT_STARTED);
            s1 = studentRepository.saveAndFlush(s1);

            Student s2 = new Student();
            s2.setUser(u2);
            s2.setStudentCode("2051999002");
            s2.setMajor(major);
            s2.setGpa(new BigDecimal("3.30"));
            s2.setInternStatus(InternStatus.NOT_STARTED);
            s2 = studentRepository.saveAndFlush(s2);

            Application a1 = new Application();
            a1.setStudent(s1);
            a1.setPosition(pos);
            a1.setBatch(closedBatch);
            a1.setStatus(ApplicationStatus.PENDING);
            a1.setRegisteredDate(LocalDate.now().minusDays(10));
            a1 = applicationRepository.saveAndFlush(a1);

            Application a2 = new Application();
            a2.setStudent(s2);
            a2.setPosition(pos);
            a2.setBatch(closedBatch);
            a2.setStatus(ApplicationStatus.PENDING);
            a2.setRegisteredDate(LocalDate.now().minusDays(10));
            a2 = applicationRepository.saveAndFlush(a2);

            return new Fixture(company.getUser().getId(), closedBatch.getId(), pos.getId(),
                    a1.getId(), a2.getId(), u1.getId(), u2.getId());
        });

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger businessFailCount = new AtomicInteger();

        try {
            Callable<Void> task1 = () -> {
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                try {
                    applicationService.reviewApplication(fx.companyUserId(), fx.app1Id(), true);
                    successCount.incrementAndGet();
                } catch (BusinessException ex) {
                    businessFailCount.incrementAndGet();
                }
                return null;
            };
            Callable<Void> task2 = () -> {
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                try {
                    applicationService.reviewApplication(fx.companyUserId(), fx.app2Id(), true);
                    successCount.incrementAndGet();
                } catch (BusinessException ex) {
                    businessFailCount.incrementAndGet();
                }
                return null;
            };

            List<Future<Void>> futures = List.of(pool.submit(task1), pool.submit(task2));
            ready.await(5, TimeUnit.SECONDS);
            start.countDown();

            for (Future<Void> f : futures) {
                f.get(15, TimeUnit.SECONDS);
            }

            long approvedInDb = applicationRepository.countByPositionIdAndStatus(
                    fx.positionId(), ApplicationStatus.APPROVED);
            assertEquals(1, successCount.get(), "Chỉ đúng 1 luồng duyệt được thành công với quota = 1");
            assertEquals(1, businessFailCount.get(), "Luồng còn lại phải bị chặn vì đã đủ chỉ tiêu");
            assertEquals(1L, approvedInDb, "Số hồ sơ APPROVED trong DB không được vượt quá quota = 1");
        } finally {
            pool.shutdownNow();
            transactionTemplate.executeWithoutResult(status -> {
                notificationRepository.deleteAll(notificationRepository.findByUserIdOrderByCreatedAtDesc(fx.user1Id()));
                notificationRepository.deleteAll(notificationRepository.findByUserIdOrderByCreatedAtDesc(fx.user2Id()));
                applicationRepository.deleteById(fx.app1Id());
                applicationRepository.deleteById(fx.app2Id());
                positionRepository.deleteById(fx.positionId());
                batchRepository.deleteById(fx.batchId());
                studentRepository.findByUserId(fx.user1Id()).ifPresent(studentRepository::delete);
                studentRepository.findByUserId(fx.user2Id()).ifPresent(studentRepository::delete);
                userRepository.deleteById(fx.user1Id());
                userRepository.deleteById(fx.user2Id());
            });
        }
    }
}
