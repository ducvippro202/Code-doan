package vn.edu.tlu.gims.dto.account;

import java.util.ArrayList;
import java.util.List;

public class StudentImportResultDto {

    private boolean dryRun;
    private String fileName;
    private int totalRows;
    private int validCount;
    private int createdCount;
    private int duplicateCount;
    private int invalidCount;
    private List<StudentImportRowDto> rows = new ArrayList<>();

    public StudentImportResultDto() {}

    public boolean isDryRun() { return dryRun; }
    public void setDryRun(boolean dryRun) { this.dryRun = dryRun; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public int getTotalRows() { return totalRows; }
    public void setTotalRows(int totalRows) { this.totalRows = totalRows; }

    public int getValidCount() { return validCount; }
    public void setValidCount(int validCount) { this.validCount = validCount; }

    public int getCreatedCount() { return createdCount; }
    public void setCreatedCount(int createdCount) { this.createdCount = createdCount; }

    public int getDuplicateCount() { return duplicateCount; }
    public void setDuplicateCount(int duplicateCount) { this.duplicateCount = duplicateCount; }

    public int getInvalidCount() { return invalidCount; }
    public void setInvalidCount(int invalidCount) { this.invalidCount = invalidCount; }

    public List<StudentImportRowDto> getRows() { return rows; }
    public void setRows(List<StudentImportRowDto> rows) { this.rows = rows; }
}
