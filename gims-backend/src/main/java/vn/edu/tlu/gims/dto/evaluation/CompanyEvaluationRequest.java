package vn.edu.tlu.gims.dto.evaluation;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class CompanyEvaluationRequest {
    @NotNull(message = "Điểm tinh thần làm việc không được để trống")
    @DecimalMin(value = "0.0", message = "Điểm phải từ 0 đến 10")
    @DecimalMax(value = "10.0", message = "Điểm phải từ 0 đến 10")
    private BigDecimal scoreAttitude;

    @NotNull(message = "Điểm kỹ năng chuyên môn không được để trống")
    @DecimalMin(value = "0.0", message = "Điểm phải từ 0 đến 10")
    @DecimalMax(value = "10.0", message = "Điểm phải từ 0 đến 10")
    private BigDecimal scoreTechnical;

    @NotNull(message = "Điểm kỹ năng giao tiếp không được để trống")
    @DecimalMin(value = "0.0", message = "Điểm phải từ 0 đến 10")
    @DecimalMax(value = "10.0", message = "Điểm phải từ 0 đến 10")
    private BigDecimal scoreCommunication;

    @NotNull(message = "Điểm tính chủ động, sáng tạo không được để trống")
    @DecimalMin(value = "0.0", message = "Điểm phải từ 0 đến 10")
    @DecimalMax(value = "10.0", message = "Điểm phải từ 0 đến 10")
    private BigDecimal scoreCreativity;

    @NotNull(message = "Điểm hoàn thành đúng deadline không được để trống")
    @DecimalMin(value = "0.0", message = "Điểm phải từ 0 đến 10")
    @DecimalMax(value = "10.0", message = "Điểm phải từ 0 đến 10")
    private BigDecimal scoreDeadline;

    private String companyComment;

    public BigDecimal getScoreAttitude() { return scoreAttitude; }
    public void setScoreAttitude(BigDecimal scoreAttitude) { this.scoreAttitude = scoreAttitude; }

    public BigDecimal getScoreTechnical() { return scoreTechnical; }
    public void setScoreTechnical(BigDecimal scoreTechnical) { this.scoreTechnical = scoreTechnical; }

    public BigDecimal getScoreCommunication() { return scoreCommunication; }
    public void setScoreCommunication(BigDecimal scoreCommunication) { this.scoreCommunication = scoreCommunication; }

    public BigDecimal getScoreCreativity() { return scoreCreativity; }
    public void setScoreCreativity(BigDecimal scoreCreativity) { this.scoreCreativity = scoreCreativity; }

    public BigDecimal getScoreDeadline() { return scoreDeadline; }
    public void setScoreDeadline(BigDecimal scoreDeadline) { this.scoreDeadline = scoreDeadline; }

    public String getCompanyComment() { return companyComment; }
    public void setCompanyComment(String companyComment) { this.companyComment = companyComment; }
}
