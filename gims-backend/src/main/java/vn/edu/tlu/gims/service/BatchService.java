package vn.edu.tlu.gims.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.tlu.gims.dto.batch.BatchDto;
import vn.edu.tlu.gims.dto.batch.BatchRequest;
import vn.edu.tlu.gims.entity.InternshipBatch;
import vn.edu.tlu.gims.entity.enums.BatchStatus;
import vn.edu.tlu.gims.exception.BusinessException;
import vn.edu.tlu.gims.exception.ResourceNotFoundException;
import vn.edu.tlu.gims.repository.InternshipBatchRepository;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class BatchService {

    private static final DateTimeFormatter VN_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final InternshipBatchRepository batchRepository;

    public BatchService(InternshipBatchRepository batchRepository) {
        this.batchRepository = batchRepository;
    }

    @Transactional(readOnly = true)
    public List<BatchDto> getAllBatches() {
        return batchRepository.findAllByOrderByIdDesc().stream()
                .map(BatchDto::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public BatchDto getActiveBatch() {
        InternshipBatch batch = findActiveOrLatestBatch();
        return BatchDto.fromEntity(batch);
    }

    public InternshipBatch findActiveOrLatestBatch() {
        return batchRepository.findFirstByStatusOrderByIdDesc(BatchStatus.OPEN)
                .or(() -> batchRepository.findFirstByStatusOrderByIdDesc(BatchStatus.CLOSED))
                .or(() -> batchRepository.findFirstByOrderByIdDesc())
                .orElseThrow(() -> new ResourceNotFoundException("Hệ thống chưa có đợt thực tập nào"));
    }

    @Transactional
    public BatchDto createBatch(BatchRequest req) {
        validateBatchDates(req);
        BatchStatus targetStatus = parseStatus(req.getStatus(), BatchStatus.OPEN);
        ensureSingleOpenBatch(targetStatus, null);

        InternshipBatch batch = new InternshipBatch();
        applyFields(batch, req, targetStatus);
        return BatchDto.fromEntity(batchRepository.save(batch));
    }

    @Transactional
    public BatchDto updateBatch(Long id, BatchRequest req) {
        InternshipBatch batch = batchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đợt đăng ký ID=" + id));
        validateBatchDates(req);
        BatchStatus targetStatus = parseStatus(req.getStatus(), batch.getStatus());
        ensureSingleOpenBatch(targetStatus, id);

        applyFields(batch, req, targetStatus);
        return BatchDto.fromEntity(batchRepository.save(batch));
    }

    @Transactional
    public BatchDto toggleStatus(Long id) {
        InternshipBatch batch = batchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đợt đăng ký ID=" + id));
        if (batch.getStatus() == BatchStatus.COMPLETED) {
            throw new BusinessException("Không thể thay đổi trạng thái của đợt đã kết thúc");
        }
        BatchStatus nextStatus = batch.getStatus() == BatchStatus.OPEN ? BatchStatus.CLOSED : BatchStatus.OPEN;
        if (nextStatus == BatchStatus.OPEN) {
            ensureSingleOpenBatch(BatchStatus.OPEN, id);
            if (batch.getRegEnd() != null && batch.getRegEnd().isBefore(LocalDate.now())) {
                throw new BusinessException("Hạn đăng ký (" + batch.getRegEnd().format(VN_DATE)
                        + ") đã qua. Vui lòng cập nhật hạn đăng ký mới trước khi mở lại đợt.");
            }
        }
        batch.setStatus(nextStatus);
        return BatchDto.fromEntity(batchRepository.save(batch));
    }

    private void validateBatchDates(BatchRequest req) {
        if (req.getRegEnd().isBefore(req.getRegStart())) {
            throw new BusinessException("Hạn đăng ký phải sau hoặc bằng ngày mở đăng ký");
        }
        if (req.getInternStart().isBefore(req.getRegEnd())) {
            throw new BusinessException("Ngày bắt đầu thực tập phải sau hoặc bằng hạn đăng ký");
        }
        if (req.getInternEnd().isBefore(req.getInternStart())) {
            throw new BusinessException("Ngày kết thúc thực tập phải sau hoặc bằng ngày bắt đầu thực tập");
        }
    }

    private BatchStatus parseStatus(String raw, BatchStatus defaultStatus) {
        if (raw == null || raw.isBlank()) {
            return defaultStatus;
        }
        try {
            return BatchStatus.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("Trạng thái đợt đăng ký không hợp lệ: " + raw);
        }
    }

    private void ensureSingleOpenBatch(BatchStatus targetStatus, Long currentBatchId) {
        if (targetStatus != BatchStatus.OPEN) {
            return;
        }
        boolean anotherOpen = currentBatchId == null
                ? batchRepository.existsByStatus(BatchStatus.OPEN)
                : batchRepository.existsByStatusAndIdNot(BatchStatus.OPEN, currentBatchId);
        if (anotherOpen) {
            throw new BusinessException("Hiện đang có một đợt đăng ký ở trạng thái Đang mở. Vui lòng đóng đợt hiện tại trước khi mở đợt khác.");
        }
    }

    private void applyFields(InternshipBatch batch, BatchRequest req, BatchStatus targetStatus) {
        batch.setName(req.getName().trim());
        batch.setShortName(req.getShortName().trim());
        batch.setRegStart(req.getRegStart());
        batch.setRegEnd(req.getRegEnd());
        batch.setInternStart(req.getInternStart());
        batch.setInternEnd(req.getInternEnd());
        batch.setStatus(targetStatus);
        batch.setNote(req.getNote());
    }
}
