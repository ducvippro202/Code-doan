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

import java.util.List;

@Service
public class BatchService {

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
        InternshipBatch batch = new InternshipBatch();
        applyFields(batch, req);
        return BatchDto.fromEntity(batchRepository.save(batch));
    }

    @Transactional
    public BatchDto updateBatch(Long id, BatchRequest req) {
        InternshipBatch batch = batchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đợt đăng ký ID=" + id));
        validateBatchDates(req);
        applyFields(batch, req);
        return BatchDto.fromEntity(batchRepository.save(batch));
    }

    @Transactional
    public BatchDto toggleStatus(Long id) {
        InternshipBatch batch = batchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đợt đăng ký ID=" + id));
        if (batch.getStatus() == BatchStatus.COMPLETED) {
            throw new BusinessException("Không thể thay đổi trạng thái của đợt đã kết thúc");
        }
        batch.setStatus(batch.getStatus() == BatchStatus.OPEN ? BatchStatus.CLOSED : BatchStatus.OPEN);
        return BatchDto.fromEntity(batchRepository.save(batch));
    }

    private void validateBatchDates(BatchRequest req) {
        if (req.getRegEnd().isBefore(req.getRegStart())) {
            throw new BusinessException("Hạn đăng ký phải sau hoặc bằng ngày mở đăng ký");
        }
        if (req.getInternEnd().isBefore(req.getInternStart())) {
            throw new BusinessException("Ngày kết thúc thực tập phải sau hoặc bằng ngày bắt đầu thực tập");
        }
    }

    private void applyFields(InternshipBatch batch, BatchRequest req) {
        batch.setName(req.getName().trim());
        batch.setShortName(req.getShortName().trim());
        batch.setRegStart(req.getRegStart());
        batch.setRegEnd(req.getRegEnd());
        batch.setInternStart(req.getInternStart());
        batch.setInternEnd(req.getInternEnd());
        if (req.getStatus() != null && !req.getStatus().isBlank()) {
            try {
                batch.setStatus(BatchStatus.valueOf(req.getStatus().trim().toUpperCase()));
            } catch (IllegalArgumentException ex) {
                throw new BusinessException("Trạng thái đợt đăng ký không hợp lệ: " + req.getStatus());
            }
        }
        batch.setNote(req.getNote());
    }
}
