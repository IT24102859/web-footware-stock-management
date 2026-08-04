package com.example.webfootware.dto;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
@Data
public class ReportFilter {
    @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) private LocalDate fromDate;
    @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) private LocalDate toDate;
    private Long productId; private Long categoryId; private Long brandId; private Long supplierId; private Long userId;
    private String paymentMethod; private String saleStatus; private String purchaseStatus; private String stockStatus; private Long promotionId;
}
