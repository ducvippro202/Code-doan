package vn.edu.tlu.gims.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.tlu.gims.dto.evaluation.CompanyEvaluationRequest;
import vn.edu.tlu.gims.dto.evaluation.EvaluationDto;
import vn.edu.tlu.gims.dto.evaluation.LecturerEvaluationRequest;
import vn.edu.tlu.gims.entity.*;
import vn.edu.tlu.gims.entity.enums.ApplicationStatus;
import vn.edu.tlu.gims.entity.enums.InternStatus;
import vn.edu.tlu.gims.entity.enums.NotificationType;
import vn.edu.tlu.gims.exception.BusinessException;
import vn.edu.tlu.gims.exception.ResourceNotFoundException;
import vn.edu.tlu.gims.repository.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class EvaluationService {

    private final EvaluationRepository evaluationRepository;
    private final StudentRepository studentRepository;
    private final CompanyRepository companyRepository;
    private final LecturerRepository lecturerRepository;
    private final ApplicationRepository applicationRepository;
    private final BatchService batchService;
    private final NotificationService notificationService;

    public EvaluationService(
            EvaluationRepository evaluationRepository,
            StudentRepository studentRepository,
            CompanyRepository companyRepository,
            LecturerRepository lecturerRepository,
            ApplicationRepository applicationRepository,
            BatchService batchService,
            NotificationService notificationService
    ) {
        this.evaluationRepository = evaluationRepository;
        this.studentRepository = studentRepository;
        this.companyRepository = companyRepository;
        this.lecturerRepository = lecturerRepository;
        this.applicationRepository = applicationRepository;
        this.batchService = batchService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public EvaluationDto getMyEvaluation(Long studentUserId) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ sinh viên"));
        InternshipBatch batch = findActiveBatchOrNull();
        if (batch == null) {
            return mapEvaluation(student, null, null);
        }
        return buildDtoForStudent(student, batch);
    }

    @Transactional(readOnly = true)
    public List<EvaluationDto> getCompanyEvaluations(Long companyUserId) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
        InternshipBatch batch = findActiveBatchOrNull();
        if (batch == null) {
            return Collections.emptyList();
        }

        List<Application> apps = applicationRepository
                .findApprovedByCompanyIdAndBatchIdWithStudentDetails(company.getId(), batch.getId());
        if (apps.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> studentIds = apps.stream().map(a -> a.getStudent().getId()).toList();
        Map<Long, Evaluation> evalByStudentId = evaluationRepository
                .findByStudentIdInAndBatchIdWithCompany(studentIds, batch.getId())
                .stream()
                .collect(Collectors.toMap(e -> e.getStudent().getId(), Function.identity(), (a, b) -> a));

        return apps.stream()
                .map(a -> mapEvaluation(a.getStudent(), a, evalByStudentId.get(a.getStudent().getId())))
                .toList();
    }

    @Transactional
    public EvaluationDto saveCompanyEvaluation(Long companyUserId, Long studentId, CompanyEvaluationRequest req) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sinh viên ID=" + studentId));
        InternshipBatch batch = batchService.findActiveOrLatestBatch();

        Application app = applicationRepository.findByStudentIdAndBatchId(student.getId(), batch.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Sinh viên chưa có hồ sơ đăng ký trong đợt hiện tại"));
        if (!app.getPosition().getCompany().getId().equals(company.getId())
                || app.getStatus() != ApplicationStatus.APPROVED) {
            throw new AccessDeniedException("Chỉ có thể chấm điểm sinh viên đã được duyệt tiếp nhận thực tập tại doanh nghiệp của bạn");
        }

        Evaluation eval = evaluationRepository.findByStudentIdAndBatchId(student.getId(), batch.getId())
                .orElseGet(() -> {
                    Evaluation e = new Evaluation();
                    e.setStudent(student);
                    e.setBatch(batch);
                    return e;
                });

        eval.setCompany(company);
        if (eval.getLecturer() == null && app.getLecturer() != null) {
            eval.setLecturer(app.getLecturer());
        }
        eval.setScoreAttitude(req.getScoreAttitude().setScale(2, RoundingMode.HALF_UP));
        eval.setScoreTechnical(req.getScoreTechnical().setScale(2, RoundingMode.HALF_UP));
        eval.setScoreCommunication(req.getScoreCommunication().setScale(2, RoundingMode.HALF_UP));
        eval.setScoreCreativity(req.getScoreCreativity().setScale(2, RoundingMode.HALF_UP));
        eval.setScoreDeadline(req.getScoreDeadline().setScale(2, RoundingMode.HALF_UP));

        BigDecimal sum = req.getScoreAttitude()
                .add(req.getScoreTechnical())
                .add(req.getScoreCommunication())
                .add(req.getScoreCreativity())
                .add(req.getScoreDeadline());
        BigDecimal companyScore = sum.divide(BigDecimal.valueOf(5), 2, RoundingMode.HALF_UP);
        eval.setCompanyScore(companyScore);
        eval.setCompanyComment(req.getCompanyComment() != null ? req.getCompanyComment().trim() : "");

        recalculateFinalScore(eval);
        Evaluation saved = evaluationRepository.save(eval);
        notificationService.notifyUser(
                student.getUser(),
                "Doanh nghiệp đã cập nhật điểm đánh giá",
                company.getName() + " vừa chấm điểm đánh giá quá trình thực tập của bạn: " + saved.getCompanyScore() + "/10.",
                NotificationType.EVALUATION
        );
        return mapEvaluation(student, app, saved);
    }

    @Transactional(readOnly = true)
    public List<EvaluationDto> getFacultyEvaluations() {
        InternshipBatch batch = findActiveBatchOrNull();
        List<Student> students = studentRepository.findAllWithUserAndMajorOrderByIdAsc();
        if (students.isEmpty()) {
            return Collections.emptyList();
        }
        if (batch == null) {
            return students.stream()
                    .map(sv -> mapEvaluation(sv, null, null))
                    .toList();
        }
        List<Long> studentIds = students.stream().map(Student::getId).toList();
        Map<Long, Application> appByStudentId = applicationRepository
                .findByStudentIdInAndBatchIdWithDetails(studentIds, batch.getId())
                .stream()
                .collect(Collectors.toMap(a -> a.getStudent().getId(), Function.identity(), (a, b) -> a));
        Map<Long, Evaluation> evalByStudentId = evaluationRepository
                .findByStudentIdInAndBatchIdWithCompany(studentIds, batch.getId())
                .stream()
                .collect(Collectors.toMap(e -> e.getStudent().getId(), Function.identity(), (a, b) -> a));

        return students.stream()
                .map(sv -> mapEvaluation(sv, appByStudentId.get(sv.getId()), evalByStudentId.get(sv.getId())))
                .toList();
    }

    @Transactional
    public EvaluationDto saveLecturerEvaluation(Long lecturerUserId, Long studentId, LecturerEvaluationRequest req) {
        Lecturer lecturer = lecturerRepository.findByUserId(lecturerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ giảng viên"));
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sinh viên ID=" + studentId));
        InternshipBatch batch = batchService.findActiveOrLatestBatch();

        Optional<Application> appOpt = applicationRepository.findByStudentIdAndBatchId(student.getId(), batch.getId());
        if (appOpt.isEmpty() || appOpt.get().getStatus() != ApplicationStatus.APPROVED) {
            throw new BusinessException("Sinh viên chưa được doanh nghiệp duyệt tiếp nhận thực tập trong đợt hiện tại, chưa thể chấm điểm");
        }
        Evaluation eval = evaluationRepository.findByStudentIdAndBatchId(student.getId(), batch.getId())
                .orElseGet(() -> {
                    Evaluation e = new Evaluation();
                    e.setStudent(student);
                    e.setBatch(batch);
                    appOpt.ifPresent(a -> e.setCompany(a.getPosition().getCompany()));
                    return e;
                });

        eval.setLecturer(lecturer);
        eval.setLecturerScore(req.getLecturerScore().setScale(2, RoundingMode.HALF_UP));
        if (req.getLecturerComment() != null) {
            eval.setLecturerComment(req.getLecturerComment().trim());
        }

        recalculateFinalScore(eval);
        Evaluation saved = evaluationRepository.save(eval);
        String msg = saved.getFinalScore() != null
                ? "Giảng viên " + lecturer.getUser().getFullName() + " đã chấm điểm " + saved.getLecturerScore()
                    + "/10. Điểm tổng kết chính thức: " + saved.getFinalScore() + " (" + saved.getRankLabel() + ")."
                : "Giảng viên " + lecturer.getUser().getFullName() + " đã chấm điểm hướng dẫn: " + saved.getLecturerScore() + "/10.";
        notificationService.notifyUser(
                student.getUser(),
                "Giảng viên đã chấm điểm thực tập",
                msg,
                NotificationType.EVALUATION
        );
        return mapEvaluation(student, appOpt.orElse(null), saved);
    }

    private void recalculateFinalScore(Evaluation eval) {
        if (eval.getCompanyScore() != null && eval.getLecturerScore() != null) {
            BigDecimal finalScore = eval.getCompanyScore().multiply(new BigDecimal("0.4"))
                    .add(eval.getLecturerScore().multiply(new BigDecimal("0.6")))
                    .setScale(2, RoundingMode.HALF_UP);
            eval.setFinalScore(finalScore);
            eval.setRankLabel(resolveRankLabel(finalScore));
            if (eval.getStudent().getInternStatus() != InternStatus.COMPLETED) {
                eval.getStudent().setInternStatus(InternStatus.COMPLETED);
                studentRepository.save(eval.getStudent());
            }
        } else {
            eval.setFinalScore(null);
            eval.setRankLabel(null);
        }
    }

    private String resolveRankLabel(BigDecimal score) {
        double v = score.doubleValue();
        if (v >= 9.0) return "Xuất sắc";
        if (v >= 8.0) return "Giỏi";
        if (v >= 7.0) return "Khá";
        if (v >= 5.0) return "Trung bình";
        return "Không đạt";
    }

    private InternshipBatch findActiveBatchOrNull() {
        try {
            return batchService.findActiveOrLatestBatch();
        } catch (ResourceNotFoundException ex) {
            return null;
        }
    }

    private EvaluationDto buildDtoForStudent(Student student, InternshipBatch batch) {
        Application app = applicationRepository.findByStudentIdAndBatchId(student.getId(), batch.getId()).orElse(null);
        return buildDtoForStudent(student, batch, app);
    }

    private EvaluationDto buildDtoForStudent(Student student, InternshipBatch batch, Application app) {
        Evaluation eval = evaluationRepository.findByStudentIdAndBatchId(student.getId(), batch.getId()).orElse(null);
        return mapEvaluation(student, app, eval);
    }

    private EvaluationDto mapEvaluation(Student student, Application app, Evaluation eval) {
        EvaluationDto dto = new EvaluationDto();
        dto.setStudentId(student.getId());
        dto.setStudentName(student.getUser().getFullName());
        dto.setStudentCode(student.getStudentCode());
        dto.setAvatarLetter(student.getAvatarLetter());
        dto.setMajorName(student.getMajor().getName());

        if (app != null) {
            dto.setPositionTitle(app.getPosition().getTitle());
            dto.setCompanyId(app.getPosition().getCompany().getId());
            dto.setCompanyName(app.getPosition().getCompany().getName());
            dto.setCompanyShortName(app.getPosition().getCompany().getShortName());
            dto.setApprovalStatus(app.getStatus().name());
        } else {
            dto.setApprovalStatus("NONE");
            if (eval != null && eval.getCompany() != null) {
                dto.setCompanyId(eval.getCompany().getId());
                dto.setCompanyName(eval.getCompany().getName());
                dto.setCompanyShortName(eval.getCompany().getShortName());
            }
        }

        if (eval != null) {
            dto.setId(eval.getId());
            dto.setScoreAttitude(eval.getScoreAttitude());
            dto.setScoreTechnical(eval.getScoreTechnical());
            dto.setScoreCommunication(eval.getScoreCommunication());
            dto.setScoreCreativity(eval.getScoreCreativity());
            dto.setScoreDeadline(eval.getScoreDeadline());
            dto.setCompanyScore(eval.getCompanyScore());
            dto.setCompanyComment(eval.getCompanyComment());
            dto.setLecturerScore(eval.getLecturerScore());
            dto.setLecturerComment(eval.getLecturerComment());
            dto.setFinalScore(eval.getFinalScore());
            dto.setRankLabel(eval.getRankLabel());
            dto.setUpdatedAt(eval.getUpdatedAt());
        }
        return dto;
    }
}
