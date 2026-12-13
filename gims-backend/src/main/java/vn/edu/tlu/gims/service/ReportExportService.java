package vn.edu.tlu.gims.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.tlu.gims.dto.batch.BatchDto;
import vn.edu.tlu.gims.dto.student.StudentSummaryDto;
import vn.edu.tlu.gims.exception.BusinessException;
import vn.edu.tlu.gims.exception.ResourceNotFoundException;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ReportExportService {

    private static final Logger log = LoggerFactory.getLogger(ReportExportService.class);
    private static final DateTimeFormatter VN_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final String[] REGULAR_FONT_PATHS = {
            "C:/Windows/Fonts/arial.ttf",
            "C:/Windows/Fonts/tahoma.ttf",
            "C:/Windows/Fonts/times.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf"
    };

    private static final String[] BOLD_FONT_PATHS = {
            "C:/Windows/Fonts/arialbd.ttf",
            "C:/Windows/Fonts/tahomabd.ttf",
            "C:/Windows/Fonts/timesbd.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
            "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf"
    };

    private final StudentQueryService studentQueryService;
    private final BatchService batchService;

    public ReportExportService(StudentQueryService studentQueryService, BatchService batchService) {
        this.studentQueryService = studentQueryService;
        this.batchService = batchService;
    }

    @Transactional(readOnly = true)
    public byte[] exportGradesExcel() {
        List<StudentSummaryDto> students = studentQueryService.getAllStudentsForFaculty(null, null);
        String batchLabel = resolveActiveBatchLabel();

        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            // Styles
            XSSFColor navyBg = new XSSFColor(new byte[]{(byte) 26, (byte) 53, (byte) 96}, null);
            XSSFColor subtleBg = new XSSFColor(new byte[]{(byte) 240, (byte) 244, (byte) 248}, null);

            XSSFFont titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 14);
            titleFont.setColor(navyBg);

            XSSFFont subtitleFont = workbook.createFont();
            subtitleFont.setItalic(true);
            subtitleFont.setFontHeightInPoints((short) 10);

            XSSFFont headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setFontHeightInPoints((short) 10);
            headerFont.setColor(IndexedColors.WHITE.getIndex());

            XSSFFont boldFont = workbook.createFont();
            boldFont.setBold(true);
            boldFont.setFontHeightInPoints((short) 10);

            CellStyle titleStyle = workbook.createCellStyle();
            titleStyle.setFont(titleFont);
            titleStyle.setAlignment(HorizontalAlignment.CENTER);
            titleStyle.setVerticalAlignment(VerticalAlignment.CENTER);

            CellStyle subtitleStyle = workbook.createCellStyle();
            subtitleStyle.setFont(subtitleFont);
            subtitleStyle.setAlignment(HorizontalAlignment.CENTER);

            XSSFCellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(navyBg);
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setWrapText(true);
            applyThinBorder(headerStyle);

            CellStyle textCell = workbook.createCellStyle();
            textCell.setVerticalAlignment(VerticalAlignment.CENTER);
            textCell.setWrapText(true);
            applyThinBorder(textCell);

            CellStyle centerCell = workbook.createCellStyle();
            centerCell.setAlignment(HorizontalAlignment.CENTER);
            centerCell.setVerticalAlignment(VerticalAlignment.CENTER);
            applyThinBorder(centerCell);

            CellStyle scoreCell = workbook.createCellStyle();
            scoreCell.setAlignment(HorizontalAlignment.CENTER);
            scoreCell.setVerticalAlignment(VerticalAlignment.CENTER);
            scoreCell.setDataFormat(workbook.createDataFormat().getFormat("0.00"));
            applyThinBorder(scoreCell);

            XSSFCellStyle summaryLabelStyle = workbook.createCellStyle();
            summaryLabelStyle.setFont(boldFont);
            summaryLabelStyle.setFillForegroundColor(subtleBg);
            summaryLabelStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            applyThinBorder(summaryLabelStyle);

            // ========== SHEET 1: Bảng điểm thực tập ==========
            Sheet gradeSheet = workbook.createSheet("Bảng điểm thực tập");
            Row r0 = gradeSheet.createRow(0);
            r0.setHeightInPoints(26);
            Cell titleCell = r0.createCell(0);
            titleCell.setCellValue("TRƯỜNG ĐẠI HỌC THỦY LỢI — KHOA CNTT — BẢNG ĐIỂM THỰC TẬP TỐT NGHIỆP");
            titleCell.setCellStyle(titleStyle);
            gradeSheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 12));

            Row r1 = gradeSheet.createRow(1);
            Cell subCell = r1.createCell(0);
            subCell.setCellValue(batchLabel + "  |  Ngày xuất: " + LocalDate.now().format(VN_DATE)
                    + "  |  Công thức: 0.4 × Điểm DN + 0.6 × Điểm GV");
            subCell.setCellStyle(subtitleStyle);
            gradeSheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 12));

            String[] headers = {
                    "STT", "MSSV", "Họ và tên", "Lớp", "Chuyên ngành",
                    "Doanh nghiệp", "Vị trí thực tập", "GVHD",
                    "Điểm DN (40%)", "Điểm GV (60%)", "Tổng kết", "Xếp loại", "Nhận xét GV"
            };
            int[] colWidths = {6, 14, 24, 12, 22, 26, 26, 22, 13, 13, 12, 14, 34};

            Row headerRow = gradeSheet.createRow(3);
            headerRow.setHeightInPoints(26);
            for (int i = 0; i < headers.length; i++) {
                Cell c = headerRow.createCell(i);
                c.setCellValue(headers[i]);
                c.setCellStyle(headerStyle);
                gradeSheet.setColumnWidth(i, colWidths[i] * 256);
            }

            int rowIdx = 4;
            int stt = 1;
            for (StudentSummaryDto sv : students) {
                Row row = gradeSheet.createRow(rowIdx++);
                createCenteredCell(row, 0, String.valueOf(stt++), centerCell);
                createTextCell(row, 1, sv.getStudentCode(), centerCell);
                createTextCell(row, 2, sv.getName(), textCell);
                createTextCell(row, 3, sv.getClassName(), centerCell);
                createTextCell(row, 4, sv.getMajorName(), textCell);
                createTextCell(row, 5, sv.getCompanyShortName() != null ? sv.getCompanyShortName() : "Chưa có", textCell);
                createTextCell(row, 6, sv.getPositionTitle() != null ? sv.getPositionTitle() : "Chưa đăng ký", textCell);
                createTextCell(row, 7, sv.getLecturerName() != null ? sv.getLecturerName() : "Chưa phân công", textCell);
                createScoreCell(row, 8, sv.getCompanyScore(), scoreCell, centerCell);
                createScoreCell(row, 9, sv.getLecturerScore(), scoreCell, centerCell);
                createScoreCell(row, 10, sv.getFinalScore(), scoreCell, centerCell);
                createTextCell(row, 11, sv.getRankLabel() != null ? sv.getRankLabel() : "Chưa hoàn tất", centerCell);
                createTextCell(row, 12, sv.getLecturerComment(), textCell);
            }

            // ========== SHEET 2: Thống kê tổng hợp ==========
            Sheet statsSheet = workbook.createSheet("Thống kê tổng hợp");
            statsSheet.setColumnWidth(0, 32 * 256);
            statsSheet.setColumnWidth(1, 16 * 256);

            Row s0 = statsSheet.createRow(0);
            s0.setHeightInPoints(24);
            Cell sTitle = s0.createCell(0);
            sTitle.setCellValue("THỐNG KÊ TỔNG HỢP THỰC TẬP TỐT NGHIỆP");
            sTitle.setCellStyle(titleStyle);
            statsSheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 1));

            SummaryStats stats = computeStats(students);
            int sRow = 2;
            sRow = writeStatsBlock(statsSheet, sRow, "Phân bổ trạng thái sinh viên", headerStyle, summaryLabelStyle, centerCell,
                    new Object[][]{
                            {"Đang thực tập", stats.inProgress},
                            {"Hoàn thành", stats.completed},
                            {"Cần theo dõi", stats.needsAttention},
                            {"Chưa bắt đầu", stats.notStarted},
                            {"Tổng số sinh viên", stats.total}
                    });
            sRow += 1;
            writeStatsBlock(statsSheet, sRow, "Phân bố xếp loại kết quả (đủ điểm tổng kết)", headerStyle, summaryLabelStyle, centerCell,
                    new Object[][]{
                            {"Xuất sắc (≥ 9.0)", stats.excellent},
                            {"Giỏi (8.0 – 8.9)", stats.good},
                            {"Khá (7.0 – 7.9)", stats.fair},
                            {"Trung bình (5.0 – 6.9)", stats.average},
                            {"Không đạt (< 5.0)", stats.failed},
                            {"Chưa có điểm tổng kết", stats.ungraded}
                    });

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new BusinessException("Không thể tạo tệp Excel bảng điểm: " + ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public byte[] exportSummaryPdf() {
        List<StudentSummaryDto> students = studentQueryService.getAllStudentsForFaculty(null, null);
        String batchLabel = resolveActiveBatchLabel();
        SummaryStats stats = computeStats(students);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4.rotate(), 28, 28, 28, 28);
            PdfWriter.getInstance(doc, out);
            doc.open();

            BaseFont regularBf = loadVietnameseBaseFont(false);
            BaseFont boldBf = loadVietnameseBaseFont(true);

            Color navyColor = new Color(26, 53, 96);
            Color mutedColor = new Color(90, 113, 148);
            Color headerTextColor = Color.WHITE;
            Color zebraBg = new Color(248, 250, 252);
            Color borderColor = new Color(208, 220, 234);

            Font schoolFont = new Font(boldBf, 11, Font.NORMAL, navyColor);
            Font titleFont = new Font(boldBf, 15, Font.NORMAL, navyColor);
            Font subtitleFont = new Font(regularBf, 9.5f, Font.NORMAL, mutedColor);
            Font sectionFont = new Font(boldBf, 10.5f, Font.NORMAL, navyColor);
            Font tableHeaderFont = new Font(boldBf, 8.5f, Font.NORMAL, headerTextColor);
            Font cellFont = new Font(regularBf, 8.5f, Font.NORMAL, new Color(30, 41, 57));
            Font cellBoldFont = new Font(boldBf, 8.5f, Font.NORMAL, navyColor);

            Paragraph pSchool = new Paragraph("TRƯỜNG ĐẠI HỌC THỦY LỢI — KHOA CÔNG NGHỆ THÔNG TIN", schoolFont);
            pSchool.setAlignment(Element.ALIGN_CENTER);
            doc.add(pSchool);

            Paragraph pTitle = new Paragraph("BÁO CÁO TỔNG HỢP KẾT QUẢ THỰC TẬP TỐT NGHIỆP", titleFont);
            pTitle.setAlignment(Element.ALIGN_CENTER);
            pTitle.setSpacingBefore(4);
            doc.add(pTitle);

            Paragraph pSub = new Paragraph(
                    batchLabel + "  |  Ngày xuất báo cáo: " + LocalDate.now().format(VN_DATE)
                            + "  |  Công thức: 0.4 × Điểm DN + 0.6 × Điểm GV",
                    subtitleFont
            );
            pSub.setAlignment(Element.ALIGN_CENTER);
            pSub.setSpacingAfter(12);
            doc.add(pSub);

            // Khối tổng hợp nhanh
            PdfPTable kpiTable = new PdfPTable(5);
            kpiTable.setWidthPercentage(100);
            kpiTable.setSpacingAfter(12);
            addKpiCell(kpiTable, "Tổng sinh viên", String.valueOf(stats.total), cellBoldFont, subtitleFont, zebraBg, borderColor);
            addKpiCell(kpiTable, "Đang thực tập / Hoàn thành",
                    stats.inProgress + " / " + stats.completed, cellBoldFont, subtitleFont, zebraBg, borderColor);
            addKpiCell(kpiTable, "Cần theo dõi / Chưa BĐ",
                    stats.needsAttention + " / " + stats.notStarted, cellBoldFont, subtitleFont, zebraBg, borderColor);
            addKpiCell(kpiTable, "Xuất sắc / Giỏi / Khá",
                    stats.excellent + " / " + stats.good + " / " + stats.fair, cellBoldFont, subtitleFont, zebraBg, borderColor);
            addKpiCell(kpiTable, "Trung bình / Không đạt",
                    stats.average + " / " + stats.failed, cellBoldFont, subtitleFont, zebraBg, borderColor);
            doc.add(kpiTable);

            Paragraph pTableHeading = new Paragraph("Danh sách chi tiết tiến độ và điểm thực tập sinh viên", sectionFont);
            pTableHeading.setSpacingAfter(6);
            doc.add(pTableHeading);

            PdfPTable table = new PdfPTable(new float[]{4f, 10f, 16f, 12f, 16f, 13f, 7f, 7f, 7f, 9f, 16f});
            table.setWidthPercentage(100);
            table.setHeaderRows(1);

            String[] cols = {
                    "STT", "MSSV", "Họ và tên", "Chuyên ngành", "Doanh nghiệp", "GVHD",
                    "Điểm DN", "Điểm GV", "Tổng kết", "Xếp loại", "Nhận xét GV"
            };
            for (String col : cols) {
                PdfPCell hc = new PdfPCell(new Phrase(col, tableHeaderFont));
                hc.setBackgroundColor(navyColor);
                hc.setHorizontalAlignment(Element.ALIGN_CENTER);
                hc.setVerticalAlignment(Element.ALIGN_MIDDLE);
                hc.setPadding(5);
                hc.setBorderColor(borderColor);
                table.addCell(hc);
            }

            int idx = 1;
            for (StudentSummaryDto sv : students) {
                Color rowBg = (idx % 2 == 0) ? zebraBg : Color.WHITE;
                addPdfCell(table, String.valueOf(idx++), cellFont, Element.ALIGN_CENTER, rowBg, borderColor);
                addPdfCell(table, safe(sv.getStudentCode()), cellFont, Element.ALIGN_CENTER, rowBg, borderColor);
                addPdfCell(table, safe(sv.getName()), cellBoldFont, Element.ALIGN_LEFT, rowBg, borderColor);
                addPdfCell(table, safe(sv.getMajorName()), cellFont, Element.ALIGN_LEFT, rowBg, borderColor);
                addPdfCell(table, sv.getCompanyShortName() != null ? sv.getCompanyShortName() : "Chưa có",
                        cellFont, Element.ALIGN_LEFT, rowBg, borderColor);
                addPdfCell(table, sv.getLecturerName() != null ? sv.getLecturerName() : "—",
                        cellFont, Element.ALIGN_LEFT, rowBg, borderColor);
                addPdfCell(table, formatScore(sv.getCompanyScore()), cellFont, Element.ALIGN_CENTER, rowBg, borderColor);
                addPdfCell(table, formatScore(sv.getLecturerScore()), cellFont, Element.ALIGN_CENTER, rowBg, borderColor);
                addPdfCell(table, formatScore(sv.getFinalScore()), cellBoldFont, Element.ALIGN_CENTER, rowBg, borderColor);
                addPdfCell(table, sv.getRankLabel() != null ? sv.getRankLabel() : "—",
                        cellFont, Element.ALIGN_CENTER, rowBg, borderColor);
                addPdfCell(table, safe(sv.getLecturerComment()), cellFont, Element.ALIGN_LEFT, rowBg, borderColor);
            }
            doc.add(table);

            Paragraph pSign = new Paragraph(
                    "Hà Nội, ngày " + LocalDate.now().getDayOfMonth()
                            + " tháng " + LocalDate.now().getMonthValue()
                            + " năm " + LocalDate.now().getYear()
                            + "\nTRƯỞNG KHOA / GIẢNG VIÊN PHỤ TRÁCH",
                    cellBoldFont
            );
            pSign.setAlignment(Element.ALIGN_RIGHT);
            pSign.setSpacingBefore(16);
            doc.add(pSign);

            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("Không thể tạo tệp PDF báo cáo tổng hợp: " + ex.getMessage());
        }
    }

    /**
     * Sinh tệp PDF mẫu 1 trang hợp lệ cho các bài nộp seed (khắc phục lỗi 404 khi bấm Tải tệp).
     */
    public byte[] generateDemoSubmissionPdf(String taskTitle, String studentName, String studentCode, String note) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 48, 48, 48, 48);
            PdfWriter.getInstance(doc, out);
            doc.open();

            BaseFont regularBf = loadVietnameseBaseFont(false);
            BaseFont boldBf = loadVietnameseBaseFont(true);
            Color navy = new Color(26, 53, 96);

            Paragraph pHeader = new Paragraph("TRƯỜNG ĐẠI HỌC THỦY LỢI — HỆ THỐNG GIMS",
                    new Font(boldBf, 11, Font.NORMAL, navy));
            pHeader.setAlignment(Element.ALIGN_CENTER);
            doc.add(pHeader);

            Paragraph pTitle = new Paragraph("BÁO CÁO THỰC TẬP TỐT NGHIỆP (TỆP MẪU MINH HỌA)",
                    new Font(boldBf, 15, Font.NORMAL, navy));
            pTitle.setAlignment(Element.ALIGN_CENTER);
            pTitle.setSpacingBefore(8);
            pTitle.setSpacingAfter(16);
            doc.add(pTitle);

            Font bodyBold = new Font(boldBf, 11, Font.NORMAL, Color.BLACK);
            Font bodyReg = new Font(regularBf, 11, Font.NORMAL, Color.DARK_GRAY);

            doc.add(new Paragraph("Nhiệm vụ: " + safe(taskTitle), bodyBold));
            doc.add(new Paragraph("Sinh viên thực hiện: " + safe(studentName) + " — MSSV: " + safe(studentCode), bodyReg));
            doc.add(new Paragraph("Ngày tạo tệp minh họa: " + LocalDate.now().format(VN_DATE), bodyReg));

            Paragraph pNote = new Paragraph("\nNội dung ghi chú của sinh viên:\n"
                    + (note != null && !note.isBlank() ? note : "Sinh viên nộp báo cáo tiến độ thực tập theo yêu cầu của doanh nghiệp."),
                    bodyReg);
            pNote.setSpacingBefore(12);
            doc.add(pNote);

            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("Không thể sinh tệp PDF mẫu: " + ex.getMessage());
        }
    }

    private BaseFont loadVietnameseBaseFont(boolean bold) throws IOException {
        String classpathResource = bold ? "/fonts/vietnamese-bold.ttf" : "/fonts/vietnamese-regular.ttf";
        try (InputStream is = getClass().getResourceAsStream(classpathResource)) {
            if (is != null) {
                byte[] bytes = is.readAllBytes();
                return BaseFont.createFont(
                        bold ? "vietnamese-bold.ttf" : "vietnamese-regular.ttf",
                        BaseFont.IDENTITY_H,
                        BaseFont.EMBEDDED,
                        true,
                        bytes,
                        null
                );
            }
        } catch (Exception ex) {
            log.debug("Classpath font {} unavailable: {}", classpathResource, ex.getMessage());
        }

        String[] candidates = bold ? BOLD_FONT_PATHS : REGULAR_FONT_PATHS;
        for (String pathStr : candidates) {
            Path p = Path.of(pathStr);
            if (Files.exists(p)) {
                try {
                    return BaseFont.createFont(pathStr, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                } catch (Exception ex) {
                    log.debug("System font {} failed to load: {}", pathStr, ex.getMessage());
                }
            }
        }

        log.warn("No Vietnamese TrueType font found; falling back to Helvetica (diacritics may not render)");
        return BaseFont.createFont(bold ? BaseFont.HELVETICA_BOLD : BaseFont.HELVETICA,
                BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
    }

    private String resolveActiveBatchLabel() {
        try {
            BatchDto active = batchService.getActiveBatch();
            return active.getName() != null ? active.getName() : active.getShortName();
        } catch (ResourceNotFoundException ex) {
            return "Chưa có đợt thực tập hiện hành";
        }
    }

    private int writeStatsBlock(Sheet sheet, int startRow, String heading, CellStyle headerStyle,
                                CellStyle labelStyle, CellStyle valStyle, Object[][] rows) {
        Row hRow = sheet.createRow(startRow++);
        hRow.setHeightInPoints(22);
        Cell h0 = hRow.createCell(0);
        h0.setCellValue(heading);
        h0.setCellStyle(headerStyle);
        Cell h1 = hRow.createCell(1);
        h1.setCellValue("Số lượng (SV)");
        h1.setCellStyle(headerStyle);

        for (Object[] item : rows) {
            Row r = sheet.createRow(startRow++);
            Cell c0 = r.createCell(0);
            c0.setCellValue(String.valueOf(item[0]));
            c0.setCellStyle(labelStyle);
            Cell c1 = r.createCell(1);
            c1.setCellValue(((Number) item[1]).intValue());
            c1.setCellStyle(valStyle);
        }
        return startRow;
    }

    private void addKpiCell(PdfPTable table, String label, String value, Font valueFont, Font labelFont,
                            Color bg, Color borderColor) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(bg);
        cell.setBorderColor(borderColor);
        cell.setPadding(6);
        Paragraph pLabel = new Paragraph(label, labelFont);
        pLabel.setAlignment(Element.ALIGN_CENTER);
        Paragraph pVal = new Paragraph(value, valueFont);
        pVal.setAlignment(Element.ALIGN_CENTER);
        pVal.setSpacingBefore(2);
        cell.addElement(pLabel);
        cell.addElement(pVal);
        table.addCell(cell);
    }

    private void addPdfCell(PdfPTable table, String text, Font font, int align, Color bg, Color borderColor) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(align);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setBackgroundColor(bg);
        cell.setBorderColor(borderColor);
        cell.setPadding(4.5f);
        table.addCell(cell);
    }

    private void applyThinBorder(CellStyle style) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setTopBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setBottomBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setLeftBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setRightBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
    }

    private void createCenteredCell(Row row, int col, String value, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(sanitizeSpreadsheetText(value));
        cell.setCellStyle(style);
    }

    private void createTextCell(Row row, int col, String value, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(sanitizeSpreadsheetText(value));
        cell.setCellStyle(style);
    }

    private void createScoreCell(Row row, int col, BigDecimal score, CellStyle scoreStyle, CellStyle emptyStyle) {
        Cell cell = row.createCell(col);
        if (score != null) {
            cell.setCellValue(score.doubleValue());
            cell.setCellStyle(scoreStyle);
        } else {
            cell.setCellValue("—");
            cell.setCellStyle(emptyStyle);
        }
    }

    private String sanitizeSpreadsheetText(String value) {
        if (value == null) return "";
        String trimmed = value.trim();
        if (!trimmed.isEmpty()) {
            char first = trimmed.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@') {
                return "'" + trimmed;
            }
        }
        return trimmed;
    }

    private String safe(String val) {
        return val != null && !val.isBlank() ? val : "—";
    }

    private String formatScore(BigDecimal score) {
        return score != null ? score.stripTrailingZeros().toPlainString() : "—";
    }

    private SummaryStats computeStats(List<StudentSummaryDto> students) {
        SummaryStats s = new SummaryStats();
        s.total = students.size();
        for (StudentSummaryDto sv : students) {
            if ("IN_PROGRESS".equals(sv.getInternStatus())) s.inProgress++;
            else if ("COMPLETED".equals(sv.getInternStatus())) s.completed++;
            else if ("NEEDS_ATTENTION".equals(sv.getInternStatus())) s.needsAttention++;
            else s.notStarted++;

            if (sv.getFinalScore() == null) {
                s.ungraded++;
            } else {
                double v = sv.getFinalScore().doubleValue();
                if (v >= 9.0) s.excellent++;
                else if (v >= 8.0) s.good++;
                else if (v >= 7.0) s.fair++;
                else if (v >= 5.0) s.average++;
                else s.failed++;
            }
        }
        return s;
    }

    private static class SummaryStats {
        int total;
        int inProgress;
        int completed;
        int needsAttention;
        int notStarted;
        int excellent;
        int good;
        int fair;
        int average;
        int failed;
        int ungraded;
    }
}
