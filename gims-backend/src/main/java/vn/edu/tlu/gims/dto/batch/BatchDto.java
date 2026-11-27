package vn.edu.tlu.gims.dto.batch;

import vn.edu.tlu.gims.entity.InternshipBatch;
import java.time.LocalDate;

public class BatchDto {
    private Long id;
    private String name;
    private String shortName;
    private LocalDate regStart;
    private LocalDate regEnd;
    private LocalDate internStart;
    private LocalDate internEnd;
    private String status;
    private String note;

    public static BatchDto fromEntity(InternshipBatch b) {
        BatchDto dto = new BatchDto();
        dto.setId(b.getId());
        dto.setName(b.getName());
        dto.setShortName(b.getShortName());
        dto.setRegStart(b.getRegStart());
        dto.setRegEnd(b.getRegEnd());
        dto.setInternStart(b.getInternStart());
        dto.setInternEnd(b.getInternEnd());
        dto.setStatus(b.getStatus().name());
        dto.setNote(b.getNote());
        return dto;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getShortName() { return shortName; }
    public void setShortName(String shortName) { this.shortName = shortName; }

    public LocalDate getRegStart() { return regStart; }
    public void setRegStart(LocalDate regStart) { this.regStart = regStart; }

    public LocalDate getRegEnd() { return regEnd; }
    public void setRegEnd(LocalDate regEnd) { this.regEnd = regEnd; }

    public LocalDate getInternStart() { return internStart; }
    public void setInternStart(LocalDate internStart) { this.internStart = internStart; }

    public LocalDate getInternEnd() { return internEnd; }
    public void setInternEnd(LocalDate internEnd) { this.internEnd = internEnd; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
