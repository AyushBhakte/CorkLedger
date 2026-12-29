package com.wineshop.controller;

import com.wineshop.dto.response.ExciseRegisterRowResponse;
import com.wineshop.dto.response.ProfitReportResponse;
import com.wineshop.dto.response.SaleResponse;
import com.wineshop.dto.response.SalesAggregateResponse;
import com.wineshop.service.ReportService;
import com.wineshop.service.SaleService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminReportController {

    private final ReportService reportService;
    private final SaleService saleService;

    public AdminReportController(ReportService reportService, SaleService saleService) {
        this.reportService = reportService;
        this.saleService = saleService;
    }

    @GetMapping("/sales")
    public List<SaleResponse> allSales(
            @RequestParam(required = false) Long sellerId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return saleService.listSales(sellerId, from, to);
    }

    @GetMapping("/sales/{id}")
    public SaleResponse saleDetail(@PathVariable Long id) {
        return saleService.getSaleForAdmin(id);
    }

    @GetMapping("/sales/{id}/receipt")
    public ResponseEntity<byte[]> saleReceipt(
            @PathVariable Long id, @RequestParam(defaultValue = "a5") String format) {
        byte[] pdf = saleService.generateReceiptPdfForAdmin(id, format);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=invoice-" + id + "-" + format + ".pdf")
                .body(pdf);
    }

    @GetMapping("/reports/by-brand")
    public List<SalesAggregateResponse> byBrand(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.getSalesByBrand(from, to);
    }

    @GetMapping("/reports/by-product")
    public List<SalesAggregateResponse> byProduct(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.getSalesByProduct(from, to);
    }

    @GetMapping("/reports/by-seller")
    public List<SalesAggregateResponse> bySeller(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.getSalesBySeller(from, to);
    }

    @GetMapping("/reports/profit")
    public ProfitReportResponse profitReport(
            @RequestParam(defaultValue = "day") String groupBy,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.getProfitReport(groupBy, from, to);
    }

    @GetMapping("/reports/excise-register")
    public List<ExciseRegisterRowResponse> exciseRegister(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return reportService.getExciseDailyRegister(date);
    }

    @GetMapping("/reports/export/pdf")
    public ResponseEntity<byte[]> exportPdf(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        byte[] pdf = reportService.exportSalesPdf(from, to);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=sales-report.pdf")
                .body(pdf);
    }

    @GetMapping("/reports/export/excel")
    public ResponseEntity<byte[]> exportExcel(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        byte[] xlsx = reportService.exportSalesExcel(from, to);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=sales-report.xlsx")
                .body(xlsx);
    }
}
