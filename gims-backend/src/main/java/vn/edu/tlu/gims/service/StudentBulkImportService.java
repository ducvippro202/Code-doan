package vn.edu.tlu.gims.service;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.tlu.gims.dto.account.StudentImportResultDto;
import vn.edu.tlu.gims.dto.account.StudentImportRowDto;
import vn.edu.tlu.gims.entity.Major;
import vn.edu.tlu.gims.entity.Student;
import vn.edu.tlu.gims.entity.User;
import vn.edu.tlu.gims.entity.enums.InternStatus;
import vn.edu.tlu.gims.entity.enums.Role;
import vn.edu.tlu.gims.exception.BusinessException;
import vn.edu.tlu.gims.repository.MajorRepository;
import vn.edu.tlu.gims.repository.StudentRepository;
import vn.edu.tlu.gims.repository.UserRepository;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class StudentBulkImportService {

    public static final int MAX_IMPORT_ROWS = 500;
    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024L * 1024L;
    public static final String STUDENT_EMAIL_DOMAIN = "@e.tlu.edu.vn";

    private static final DateTimeFormatter VN_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Pattern STUDENT_CODE_PATTERN = Pattern.compile("^[a-zA-Z0-9._-]{6,30}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9+\\-\\s().]{8,20}$");

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final MajorRepository majorRepository;
    private final PasswordEncoder passwordEncoder;
    private final FileSignatureValidator fileSignatureValidator;

    public StudentBulkImportService(
            UserRepository userRepository,
            StudentRepository studentRepository,
            MajorRepository majorRepository,
            PasswordEncoder passwordEncoder,
            FileSignatureValidator fileSignatureValidator
    ) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.majorRepository = majorRepository;
        this.passwordEncoder = passwordEncoder;
        this.fileSignatureValidator = fileSignatureValidator;
    }

    public byte[] generateTemplateExcel() {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            XSSFColor navyBg = new XSSFColor(new byte[]{(byte) 26, (byte) 53, (byte) 96}, null);
            XSSFColor hintBg = new XSSFColor(new byte[]{(byte) 240, (byte) 244, (byte) 248}, null);

            XSSFFont headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setFontHeightInPoints((short) 10);
            headerFont.setColor(IndexedColors.WHITE.getIndex());

            XSSFFont boldFont = workbook.createFont();
            boldFont.setBold(true);
            boldFont.setFontHeightInPoints((short) 10);

            XSSFCellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(navyBg);
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setWrapText(true);
            applyThinBorder(headerStyle);

            CellStyle textStyle = workbook.createCellStyle();
            textStyle.setDataFormat(workbook.createDataFormat().getFormat("@"));
            textStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            applyThinBorder(textStyle);

            CellStyle centerTextStyle = workbook.createCellStyle();
            centerTextStyle.setDataFormat(workbook.createDataFormat().getFormat("@"));
            centerTextStyle.setAlignment(HorizontalAlignment.CENTER);
            centerTextStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            applyThinBorder(centerTextStyle);

            XSSFCellStyle noteStyle = workbook.createCellStyle();
            noteStyle.setFont(boldFont);
            noteStyle.setFillForegroundColor(hintBg);
            noteStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            noteStyle.setWrapText(true);

            // Sheet 1: Danh sách sinh viên
            Sheet sheet = workbook.createSheet("Danh sách sinh viên");
            String[] headers = {
                    "MSSV (*)",
                    "Họ và tên (*)",
                    "Lớp",
                    "GPA",
                    "Email (để trống tự sinh @e.tlu.edu.vn)",
                    "Số điện thoại"
            };
            int[] widths = {16, 28, 14, 10, 36, 16};

            Row headerRow = sheet.createRow(0);
            headerRow.setHeightInPoints(28);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, widths[i] * 256);
            }

            String[][] examples = {
                    {"2251172379", "Nguyễn Thị Thanh Huyền", "64CNTT1", "3.45", "", "0981234567"},
                    {"2251172380", "Trần Minh Đức", "64CNTT2", "3.20", "2251172380@e.tlu.edu.vn", "0912345678"}
            };
            for (int r = 0; r < examples.length; r++) {
                Row row = sheet.createRow(r + 1);
                row.setHeightInPoints(20);
                for (int c = 0; c < examples[r].length; c++) {
                    Cell cell = row.createCell(c);
                    cell.setCellValue(examples[r][c]);
                    cell.setCellStyle(c == 0 || c == 2 || c == 3 ? centerTextStyle : textStyle);
                }
            }
            sheet.createFreezePane(0, 1);

            // Sheet 2: Hướng dẫn nhập
            Sheet guideSheet = workbook.createSheet("Hướng dẫn");
            guideSheet.setColumnWidth(0, 88 * 256);
            String[] guideLines = {
                    "HƯỚNG DẪN NHẬP DANH SÁCH SINH VIÊN HÀNG LOẠT — HỆ THỐNG GIMS (KHOA CNTT - ĐH THỦY LỢI)",
                    "1. Cột bắt buộc: 'MSSV' (6–30 ký tự, không khoảng trắng) và 'Họ và tên' (hoặc tách 2 cột 'Họ đệm' và 'Tên').",
                    "2. Các cột tùy chọn: 'Lớp', 'GPA' (từ 0.00 đến 4.00), 'Email', 'Số điện thoại'.",
                    "3. Quy tắc tự động cấp tài khoản:",
                    "   - Tên đăng nhập (Username): lấy theo Email sinh viên; nếu để trống cột Email, hệ thống tự sinh <MSSV>@e.tlu.edu.vn.",
                    "   - Mật khẩu khởi tạo: chính là MSSV của từng sinh viên (sinh viên đăng nhập xong tự đổi tại Hồ sơ cá nhân).",
                    "4. Hỗ trợ cả tệp Excel (.xlsx) và .csv (UTF-8), tối đa 500 sinh viên mỗi lần tải lên.",
                    "5. Xóa 2 dòng sinh viên ví dụ ở sheet 'Danh sách sinh viên' và dán danh sách thực tế trước khi tải lên hệ thống."
            };
            for (int i = 0; i < guideLines.length; i++) {
                Row row = guideSheet.createRow(i);
                row.setHeightInPoints(i == 0 ? 26 : 20);
                Cell cell = row.createCell(0);
                cell.setCellValue(guideLines[i]);
                if (i == 0) {
                    cell.setCellStyle(noteStyle);
                }
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new BusinessException("Không thể khởi tạo tệp Excel mẫu: " + ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public StudentImportResultDto previewImport(MultipartFile file) {
        return processFile(file, true);
    }

    @Transactional
    public StudentImportResultDto importStudents(MultipartFile file) {
        return processFile(file, false);
    }

    public byte[] generateResultExcel(List<StudentImportRowDto> rows) {
        if (rows == null || rows.isEmpty()) {
            throw new BusinessException("Không có dữ liệu tài khoản sinh viên để xuất tệp Excel");
        }
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            XSSFColor navyBg = new XSSFColor(new byte[]{(byte) 26, (byte) 53, (byte) 96}, null);

            XSSFFont titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 13);
            titleFont.setColor(navyBg);

            XSSFFont subtitleFont = workbook.createFont();
            subtitleFont.setItalic(true);
            subtitleFont.setFontHeightInPoints((short) 10);

            XSSFFont headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setFontHeightInPoints((short) 10);
            headerFont.setColor(IndexedColors.WHITE.getIndex());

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

            CellStyle textStyle = workbook.createCellStyle();
            textStyle.setDataFormat(workbook.createDataFormat().getFormat("@"));
            textStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            textStyle.setWrapText(true);
            applyThinBorder(textStyle);

            CellStyle centerStyle = workbook.createCellStyle();
            centerStyle.setDataFormat(workbook.createDataFormat().getFormat("@"));
            centerStyle.setAlignment(HorizontalAlignment.CENTER);
            centerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            applyThinBorder(centerStyle);

            Sheet sheet = workbook.createSheet("Tài khoản sinh viên");

            Row r0 = sheet.createRow(0);
            r0.setHeightInPoints(26);
            Cell titleCell = r0.createCell(0);
            titleCell.setCellValue("TRƯỜNG ĐẠI HỌC THỦY LỢI — KHOA CNTT — DANH SÁCH TÀI KHOẢN SINH VIÊN GIMS");
            titleCell.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 6));

            Row r1 = sheet.createRow(1);
            Cell subCell = r1.createCell(0);
            subCell.setCellValue("Ngày xuất: " + LocalDate.now().format(VN_DATE)
                    + "  |  Mật khẩu ban đầu là MSSV — sinh viên vui lòng đổi mật khẩu sau khi đăng nhập lần đầu.");
            subCell.setCellStyle(subtitleStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 6));

            String[] headers = {
                    "STT", "MSSV", "Họ và tên", "Lớp",
                    "Tên đăng nhập (Email)", "Mật khẩu khởi tạo", "Ghi chú"
            };
            int[] widths = {6, 15, 28, 13, 32, 18, 28};

            Row headerRow = sheet.createRow(3);
            headerRow.setHeightInPoints(26);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, widths[i] * 256);
            }

            int rowIdx = 4;
            int stt = 1;
            for (StudentImportRowDto item : rows) {
                Row row = sheet.createRow(rowIdx++);
                row.setHeightInPoints(20);

                Cell c0 = row.createCell(0);
                c0.setCellValue(String.valueOf(stt++));
                c0.setCellStyle(centerStyle);

                Cell c1 = row.createCell(1);
                c1.setCellValue(safeExcelText(item.getStudentCode()));
                c1.setCellStyle(centerStyle);

                Cell c2 = row.createCell(2);
                c2.setCellValue(safeExcelText(item.getFullName()));
                c2.setCellStyle(textStyle);

                Cell c3 = row.createCell(3);
                c3.setCellValue(safeExcelText(item.getClassName()));
                c3.setCellStyle(centerStyle);

                Cell c4 = row.createCell(4);
                c4.setCellValue(safeExcelText(item.getUsername()));
                c4.setCellStyle(textStyle);

                Cell c5 = row.createCell(5);
                c5.setCellValue(safeExcelText(
                        item.getInitialPassword() != null && !item.getInitialPassword().isBlank()
                                ? item.getInitialPassword()
                                : item.getStudentCode()
                ));
                c5.setCellStyle(centerStyle);

                Cell c6 = row.createCell(6);
                c6.setCellValue("Đổi mật khẩu tại Hồ sơ cá nhân");
                c6.setCellStyle(textStyle);
            }

            sheet.createFreezePane(0, 4);
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new BusinessException("Không thể xuất tệp Excel danh sách tài khoản: " + ex.getMessage());
        }
    }

    private StudentImportResultDto processFile(MultipartFile file, boolean dryRun) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Vui lòng chọn tệp Excel (.xlsx) hoặc .csv cần nhập");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BusinessException("Dung lượng tệp vượt quá giới hạn cho phép (5MB)");
        }

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename().trim() : "danhsach.xlsx";
        String ext = extractExtension(originalName);
        if (!"xlsx".equals(ext) && !"csv".equals(ext)) {
            throw new BusinessException("Hệ thống chỉ hỗ trợ tệp định dạng .xlsx hoặc .csv");
        }

        fileSignatureValidator.validate(file, ext);

        List<RawParsedRow> rawRows = "xlsx".equals(ext) ? parseXlsx(file) : parseCsv(file);
        if (rawRows.isEmpty()) {
            throw new BusinessException("Tệp không có dòng dữ liệu sinh viên nào bên dưới dòng tiêu đề");
        }
        if (rawRows.size() > MAX_IMPORT_ROWS) {
            throw new BusinessException("Mỗi lần nhập tối đa " + MAX_IMPORT_ROWS
                    + " sinh viên (tệp hiện có " + rawRows.size() + " dòng). Vui lòng tách thành nhiều tệp nhỏ hơn.");
        }

        // Chuẩn bị trước tập MSSV & username ứng viên để kiểm tra trùng bằng 2 câu SQL batch (0 N+1)
        Set<String> candidateCodes = new HashSet<>();
        Set<String> candidateUsernames = new HashSet<>();
        for (RawParsedRow raw : rawRows) {
            String code = trimToNull(raw.studentCode);
            if (code != null) {
                candidateCodes.add(code.toLowerCase(Locale.ROOT));
                String email = trimToNull(raw.email);
                String username = email != null
                        ? email.toLowerCase(Locale.ROOT)
                        : (code.toLowerCase(Locale.ROOT) + STUDENT_EMAIL_DOMAIN);
                candidateUsernames.add(username);
            }
        }

        Set<String> existingCodes = candidateCodes.isEmpty()
                ? Collections.emptySet()
                : new HashSet<>(studentRepository.findExistingStudentCodesLower(candidateCodes));
        Set<String> existingUsernames = candidateUsernames.isEmpty()
                ? Collections.emptySet()
                : new HashSet<>(userRepository.findExistingUsernamesLower(candidateUsernames));

        Set<String> seenCodesInFile = new HashSet<>();
        Set<String> seenUsernamesInFile = new HashSet<>();

        List<StudentImportRowDto> rowResults = new ArrayList<>(rawRows.size());
        List<StudentImportRowDto> validToCreate = new ArrayList<>();

        int validCount = 0;
        int duplicateCount = 0;
        int invalidCount = 0;

        for (RawParsedRow raw : rawRows) {
            StudentImportRowDto rowDto = new StudentImportRowDto();
            rowDto.setRowNumber(raw.rowNumber);

            String studentCode = trimToNull(raw.studentCode);
            String fullName = trimToNull(raw.fullName);
            String className = trimToNull(raw.className);
            String rawEmail = trimToNull(raw.email);
            String phone = trimToNull(raw.phone);
            String rawGpa = trimToNull(raw.gpaRaw);

            rowDto.setStudentCode(studentCode != null ? studentCode : "");
            rowDto.setFullName(fullName != null ? fullName : "");
            rowDto.setClassName(className);
            rowDto.setPhone(phone);

            List<String> errors = new ArrayList<>();
            if (studentCode == null) {
                errors.add("Thiếu MSSV");
            } else if (!STUDENT_CODE_PATTERN.matcher(studentCode).matches()) {
                errors.add("MSSV phải gồm 6–30 ký tự không dấu và không chứa khoảng trắng");
            }

            if (fullName == null) {
                errors.add("Thiếu Họ và tên");
            } else if (fullName.length() > 150) {
                errors.add("Họ và tên vượt quá 150 ký tự");
            }

            if (className != null && className.length() > 40) {
                errors.add("Tên lớp vượt quá 40 ký tự");
            }

            BigDecimal parsedGpa = null;
            if (rawGpa != null) {
                try {
                    BigDecimal val = new BigDecimal(rawGpa.replace(',', '.'));
                    if (val.compareTo(BigDecimal.ZERO) < 0 || val.compareTo(new BigDecimal("4.00")) > 0) {
                        errors.add("GPA phải nằm trong khoảng 0.00 đến 4.00");
                    } else {
                        parsedGpa = val.setScale(2, RoundingMode.HALF_UP);
                    }
                } catch (NumberFormatException ex) {
                    errors.add("GPA không đúng định dạng số (" + rawGpa + ")");
                }
            }
            rowDto.setGpa(parsedGpa);

            if (phone != null && !PHONE_PATTERN.matcher(phone).matches()) {
                errors.add("Số điện thoại không hợp lệ");
            }

            String email = null;
            String username = null;
            if (rawEmail != null) {
                String lowerEmail = rawEmail.toLowerCase(Locale.ROOT);
                if (!EMAIL_PATTERN.matcher(lowerEmail).matches() || lowerEmail.length() > 64) {
                    errors.add("Email không đúng định dạng hoặc vượt quá 64 ký tự");
                } else {
                    email = lowerEmail;
                    username = lowerEmail;
                }
            } else if (studentCode != null && STUDENT_CODE_PATTERN.matcher(studentCode).matches()) {
                email = studentCode.toLowerCase(Locale.ROOT) + STUDENT_EMAIL_DOMAIN;
                if (email.length() > 64) {
                    errors.add("Email sinh tự động vượt quá 64 ký tự");
                } else {
                    username = email;
                }
            }

            rowDto.setEmail(email);
            rowDto.setUsername(username);
            rowDto.setInitialPassword(studentCode);

            if (!errors.isEmpty()) {
                rowDto.setStatus("INVALID");
                rowDto.setReason(String.join("; ", errors));
                invalidCount++;
                rowResults.add(rowDto);
                continue;
            }

            String codeKey = studentCode.toLowerCase(Locale.ROOT);
            String userKey = username.toLowerCase(Locale.ROOT);

            if (existingCodes.contains(codeKey)) {
                rowDto.setStatus("DUPLICATE");
                rowDto.setReason("MSSV \"" + studentCode + "\" đã tồn tại trong hệ thống");
                duplicateCount++;
            } else if (existingUsernames.contains(userKey)) {
                rowDto.setStatus("DUPLICATE");
                rowDto.setReason("Email / tên đăng nhập \"" + username + "\" đã tồn tại trong hệ thống");
                duplicateCount++;
            } else if (!seenCodesInFile.add(codeKey)) {
                rowDto.setStatus("DUPLICATE");
                rowDto.setReason("Trùng MSSV \"" + studentCode + "\" với dòng phía trên trong cùng tệp");
                duplicateCount++;
            } else if (!seenUsernamesInFile.add(userKey)) {
                rowDto.setStatus("DUPLICATE");
                rowDto.setReason("Trùng email \"" + username + "\" với dòng phía trên trong cùng tệp");
                duplicateCount++;
            } else {
                rowDto.setStatus("VALID");
                rowDto.setReason(null);
                validCount++;
                validToCreate.add(rowDto);
            }

            rowResults.add(rowDto);
        }

        int createdCount = 0;
        if (!dryRun && !validToCreate.isEmpty()) {
            Major cnttMajor = resolveDefaultCnttMajor();
            List<User> usersToSave = new ArrayList<>(validToCreate.size());
            for (StudentImportRowDto item : validToCreate) {
                User user = new User(
                        item.getUsername(),
                        passwordEncoder.encode(item.getInitialPassword()),
                        item.getFullName(),
                        item.getEmail(),
                        Role.SINHVIEN
                );
                user.setPhone(item.getPhone());
                user.setActive(true);
                usersToSave.add(user);
            }
            List<User> savedUsers = userRepository.saveAll(usersToSave);

            List<Student> studentsToSave = new ArrayList<>(validToCreate.size());
            for (int i = 0; i < validToCreate.size(); i++) {
                StudentImportRowDto item = validToCreate.get(i);
                Student sv = new Student();
                sv.setUser(savedUsers.get(i));
                sv.setStudentCode(item.getStudentCode());
                sv.setMajor(cnttMajor);
                sv.setClassName(item.getClassName());
                sv.setGpa(item.getGpa());
                sv.setInternStatus(InternStatus.NOT_STARTED);
                sv.setAvatarLetter(extractAvatarLetter(item.getFullName()));
                studentsToSave.add(sv);
            }
            studentRepository.saveAll(studentsToSave);

            for (StudentImportRowDto item : validToCreate) {
                item.setStatus("CREATED");
            }
            createdCount = validToCreate.size();
        }

        StudentImportResultDto result = new StudentImportResultDto();
        result.setDryRun(dryRun);
        result.setFileName(originalName);
        result.setTotalRows(rawRows.size());
        result.setValidCount(validCount);
        result.setCreatedCount(createdCount);
        result.setDuplicateCount(duplicateCount);
        result.setInvalidCount(invalidCount);
        result.setRows(rowResults);
        return result;
    }

    private List<RawParsedRow> parseXlsx(MultipartFile file) {
        try (InputStream is = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(is)) {
            if (workbook.getNumberOfSheets() == 0) {
                throw new BusinessException("Tệp Excel không có trang tính (sheet) nào");
            }
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter(Locale.ROOT);

            int lastRow = sheet.getLastRowNum();
            int scanLimit = Math.min(lastRow, 6);
            ColumnMap colMap = null;
            int headerRowIdx = -1;

            for (int r = sheet.getFirstRowNum(); r <= scanLimit; r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;
                List<String> cells = readExcelRowCells(row, formatter);
                ColumnMap detected = detectColumnMap(cells);
                if (detected != null) {
                    colMap = detected;
                    headerRowIdx = r;
                    break;
                }
            }

            if (colMap == null) {
                throw new BusinessException(
                        "Không tìm thấy cột tiêu đề 'MSSV' và 'Họ và tên' (hoặc 'Họ đệm' + 'Tên') trong tệp Excel. "
                                + "Vui lòng tải file Excel mẫu (.xlsx) để đối chiếu."
                );
            }

            List<RawParsedRow> result = new ArrayList<>();
            for (int r = headerRowIdx + 1; r <= lastRow; r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;
                List<String> cells = readExcelRowCells(row, formatter);
                if (isAllBlank(cells)) continue;
                result.add(buildRawRow(r + 1, cells, colMap));
            }
            return result;
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("Không thể đọc tệp Excel (.xlsx). Vui lòng kiểm tra tệp có bị hỏng hoặc đặt mật khẩu không.");
        }
    }

    private List<String> readExcelRowCells(Row row, DataFormatter formatter) {
        int lastCell = Math.max(row.getLastCellNum(), 0);
        List<String> cells = new ArrayList<>(lastCell);
        for (int c = 0; c < lastCell; c++) {
            Cell cell = row.getCell(c, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
            cells.add(formatCellValue(cell, formatter));
        }
        return cells;
    }

    private String formatCellValue(Cell cell, DataFormatter formatter) {
        if (cell == null) return "";
        if (cell.getCellType() == CellType.NUMERIC && !DateUtil.isCellDateFormatted(cell)) {
            double num = cell.getNumericCellValue();
            if (!Double.isInfinite(num) && !Double.isNaN(num) && num == Math.floor(num)) {
                return BigDecimal.valueOf(num).toBigInteger().toString();
            }
            return BigDecimal.valueOf(num).stripTrailingZeros().toPlainString();
        }
        return formatter.formatCellValue(cell).trim();
    }

    private List<RawParsedRow> parseCsv(MultipartFile file) {
        List<List<String>> allLines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            boolean first = true;
            while ((line = reader.readLine()) != null) {
                if (first) {
                    first = false;
                    if (line.startsWith("\uFEFF")) {
                        line = line.substring(1);
                    }
                }
                allLines.add(parseCsvLine(line));
            }
        } catch (IOException ex) {
            throw new BusinessException("Không thể đọc tệp CSV: " + ex.getMessage());
        }

        int scanLimit = Math.min(allLines.size() - 1, 6);
        ColumnMap colMap = null;
        int headerRowIdx = -1;
        for (int r = 0; r <= scanLimit; r++) {
            ColumnMap detected = detectColumnMap(allLines.get(r));
            if (detected != null) {
                colMap = detected;
                headerRowIdx = r;
                break;
            }
        }

        if (colMap == null) {
            throw new BusinessException(
                    "Không tìm thấy cột tiêu đề 'MSSV' và 'Họ và tên' (hoặc 'Họ đệm' + 'Tên') trong tệp CSV. "
                            + "Vui lòng tải file Excel mẫu (.xlsx) để đối chiếu."
            );
        }

        List<RawParsedRow> result = new ArrayList<>();
        for (int r = headerRowIdx + 1; r < allLines.size(); r++) {
            List<String> cells = allLines.get(r);
            if (isAllBlank(cells)) continue;
            result.add(buildRawRow(r + 1, cells, colMap));
        }
        return result;
    }

    private List<String> parseCsvLine(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        char delimiter = detectCsvDelimiter(line);

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (ch == delimiter && !inQuotes) {
                cells.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        cells.add(current.toString().trim());
        return cells;
    }

    private char detectCsvDelimiter(String line) {
        int commas = 0;
        int semicolons = 0;
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') inQuotes = !inQuotes;
            else if (!inQuotes && c == ',') commas++;
            else if (!inQuotes && c == ';') semicolons++;
        }
        return semicolons > commas ? ';' : ',';
    }

    private ColumnMap detectColumnMap(List<String> headerCells) {
        int studentCodeIdx = -1;
        int fullNameIdx = -1;
        int lastNameIdx = -1;
        int firstNameIdx = -1;
        int classIdx = -1;
        int gpaIdx = -1;
        int emailIdx = -1;
        int phoneIdx = -1;

        for (int i = 0; i < headerCells.size(); i++) {
            String h = normalizeHeader(headerCells.get(i));
            if (h.isEmpty()) continue;

            if (studentCodeIdx < 0 && (h.equals("mssv") || h.equals("msv") || h.contains("ma sv")
                    || h.contains("ma sinh vien") || h.contains("ma so sinh vien") || h.equals("studentcode")
                    || h.equals("student code"))) {
                studentCodeIdx = i;
            } else if (fullNameIdx < 0 && (h.contains("ho va ten") || h.contains("ho ten")
                    || h.contains("ten sinh vien") || h.equals("fullname") || h.equals("full name")
                    || h.equals("name"))) {
                fullNameIdx = i;
            } else if (lastNameIdx < 0 && (h.equals("ho dem") || h.equals("ho lot") || h.equals("ho")
                    || h.equals("ho va ten dem"))) {
                lastNameIdx = i;
            } else if (firstNameIdx < 0 && (h.equals("ten") || h.equals("ten goi"))) {
                firstNameIdx = i;
            } else if (classIdx < 0 && (h.equals("lop") || h.contains("lop quan ly") || h.contains("lop sinh hoat")
                    || h.equals("class") || h.equals("classname") || h.equals("class name"))) {
                classIdx = i;
            } else if (gpaIdx < 0 && (h.equals("gpa") || h.contains("diem tb") || h.contains("diem trung binh")
                    || h.equals("tbc") || h.contains("diem tich luy"))) {
                gpaIdx = i;
            } else if (emailIdx < 0 && (h.contains("email") || h.contains("thu dien tu") || h.equals("mail"))) {
                emailIdx = i;
            } else if (phoneIdx < 0 && (h.equals("sdt") || h.contains("dien thoai") || h.contains("phone")
                    || h.equals("tel"))) {
                phoneIdx = i;
            }
        }

        boolean hasName = fullNameIdx >= 0 || (lastNameIdx >= 0 && firstNameIdx >= 0);
        if (studentCodeIdx < 0 || !hasName) {
            return null;
        }
        return new ColumnMap(studentCodeIdx, fullNameIdx, lastNameIdx, firstNameIdx, classIdx, gpaIdx, emailIdx, phoneIdx);
    }

    private RawParsedRow buildRawRow(int rowNumber, List<String> cells, ColumnMap map) {
        String code = getCell(cells, map.studentCodeIdx);
        String fullName;
        if (map.fullNameIdx >= 0) {
            fullName = getCell(cells, map.fullNameIdx);
        } else {
            String last = getCell(cells, map.lastNameIdx);
            String first = getCell(cells, map.firstNameIdx);
            fullName = (last + " " + first).trim().replaceAll("\\s+", " ");
        }
        return new RawParsedRow(
                rowNumber,
                code,
                fullName,
                getCell(cells, map.classIdx),
                getCell(cells, map.gpaIdx),
                getCell(cells, map.emailIdx),
                getCell(cells, map.phoneIdx)
        );
    }

    private String getCell(List<String> cells, int index) {
        if (index < 0 || index >= cells.size()) return "";
        String val = cells.get(index);
        return val != null ? val.trim() : "";
    }

    private boolean isAllBlank(List<String> cells) {
        for (String c : cells) {
            if (c != null && !c.trim().isEmpty()) return false;
        }
        return true;
    }

    private String normalizeHeader(String raw) {
        if (raw == null) return "";
        String noAccent = Normalizer.normalize(raw, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .toLowerCase(Locale.ROOT);
        // Loại bỏ phần ghi chú trong ngoặc đơn VD: "Email (để trống...)" -> "email"
        noAccent = noAccent.replaceAll("\\([^)]*\\)", " ");
        return noAccent.replaceAll("[^a-z0-9]+", " ").trim();
    }

    private Major resolveDefaultCnttMajor() {
        return majorRepository.findByCode("CNTT")
                .orElseGet(() -> majorRepository.findAll().stream()
                        .findFirst()
                        .orElseGet(() -> majorRepository.save(new Major(
                                "CNTT",
                                "Công nghệ thông tin",
                                "Đào tạo kỹ sư Công nghệ thông tin — Khoa Công nghệ thông tin, Đại học Thủy Lợi"
                        ))));
    }

    private String extractAvatarLetter(String fullName) {
        if (fullName == null || fullName.isBlank()) return "S";
        String[] parts = fullName.trim().split("\\s+");
        String lastWord = parts[parts.length - 1];
        return lastWord.substring(0, 1).toUpperCase(Locale.ROOT);
    }

    private String extractExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) return "";
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private String trimToNull(String val) {
        if (val == null) return null;
        String trimmed = val.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String safeExcelText(String value) {
        if (value == null) return "";
        if (!value.isEmpty()) {
            char first = value.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                return "'" + value;
            }
        }
        return value;
    }

    private void applyThinBorder(CellStyle style) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
    }

    private record ColumnMap(
            int studentCodeIdx,
            int fullNameIdx,
            int lastNameIdx,
            int firstNameIdx,
            int classIdx,
            int gpaIdx,
            int emailIdx,
            int phoneIdx
    ) {}

    private record RawParsedRow(
            int rowNumber,
            String studentCode,
            String fullName,
            String className,
            String gpaRaw,
            String email,
            String phone
    ) {}
}
