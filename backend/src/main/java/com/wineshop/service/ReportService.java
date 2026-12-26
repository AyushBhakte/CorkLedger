package com.wineshop.service;

import com.wineshop.dto.response.ChartPointResponse;
import com.wineshop.dto.response.DashboardStatsResponse;
import com.wineshop.dto.response.SaleResponse;
import com.wineshop.dto.response.SalesAggregateResponse;
import com.wineshop.dto.response.SellerDashboardResponse;
import com.wineshop.entity.enums.AccountStatus;
import com.wineshop.entity.enums.BottleStatus;
import com.wineshop.repository.BottleRepository;
import com.wineshop.repository.BrandRepository;
import com.wineshop.repository.ProductRepository;
import com.wineshop.repository.SaleItemRepository;
import com.wineshop.repository.SaleRepository;
import com.wineshop.util.ExcelReportGenerator;
import com.wineshop.util.PdfReportGenerator;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {

    private static final DateTimeFormatter DAY_LABEL = DateTimeFormatter.ofPattern("dd MMM");
    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MMM yy");

    private final BrandRepository brandRepository;
    private final ProductRepository productRepository;
    private final BottleRepository bottleRepository;
    private final SaleRepository saleRepository;
    private final SaleItemRepository saleItemRepository;
    private final InventoryService inventoryService;
    private final SaleService saleService;
    private final ShopSettingsService shopSettingsService;

    public ReportService(
            BrandRepository brandRepository,
            ProductRepository productRepository,
            BottleRepository bottleRepository,
            SaleRepository saleRepository,
            SaleItemRepository saleItemRepository,
            InventoryService inventoryService,
            SaleService saleService,
            ShopSettingsService shopSettingsService) {
        this.brandRepository = brandRepository;
        this.productRepository = productRepository;
        this.bottleRepository = bottleRepository;
        this.saleRepository = saleRepository;
        this.saleItemRepository = saleItemRepository;
        this.inventoryService = inventoryService;
        this.saleService = saleService;
        this.shopSettingsService = shopSettingsService;
    }

    @Transactional(readOnly = true)
    public DashboardStatsResponse getAdminDashboardStats() {
        DashboardStatsResponse stats = new DashboardStatsResponse();
        stats.setTotalBrands(brandRepository.countByStatus(AccountStatus.ACTIVE));
        stats.setTotalProducts(productRepository.countByStatus(AccountStatus.ACTIVE));

        long available = bottleRepository.countByStatus(BottleStatus.AVAILABLE);
        long sold = bottleRepository.countByStatus(BottleStatus.SOLD);
        long damaged = bottleRepository.countByStatus(BottleStatus.DAMAGED);
        stats.setTotalBottlesAvailable(available);
        stats.setTotalBottlesSold(sold);
        stats.setTotalBottlesDamaged(damaged);
        stats.setTotalPhysicalBottles(available + sold + damaged);

        LocalDate today = LocalDate.now();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime tomorrowStart = today.plusDays(1).atStartOfDay();
        stats.setTodaySales(saleRepository.sumRevenueBetween(todayStart, tomorrowStart));
        stats.setTodayBottlesSold(saleRepository.sumBottlesBetween(todayStart, tomorrowStart));

        LocalDateTime monthStart = today.withDayOfMonth(1).atStartOfDay();
        stats.setMonthlySales(saleRepository.sumRevenueBetween(monthStart, tomorrowStart));
        stats.setMonthlyBottlesSold(saleRepository.sumBottlesBetween(monthStart, tomorrowStart));

        stats.setTotalRevenue(saleRepository.sumTotalRevenue());
        stats.setLowStockCount(inventoryService.getLowStockProducts().size());
        return stats;
    }

    @Transactional(readOnly = true)
    public SellerDashboardResponse getSellerDashboard(Long sellerId) {
        SellerDashboardResponse res = new SellerDashboardResponse();
        res.setTotalAvailableBottles(bottleRepository.countByStatus(BottleStatus.AVAILABLE));

        LocalDate today = LocalDate.now();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime tomorrowStart = today.plusDays(1).atStartOfDay();
        res.setTodayPersonalSales(saleRepository.sumRevenueBySellerBetween(sellerId, todayStart, tomorrowStart));
        res.setTodayPersonalBottles(saleRepository.sumBottlesBySellerBetween(sellerId, todayStart, tomorrowStart));
        List<SaleResponse> todayList = saleService.listSales(sellerId, today, today);
        res.setTodayPersonalTransactions(todayList.size());

        List<SaleResponse> recent = saleService.listSales(sellerId, null, null);
        res.setRecentTransactions(recent.size() > 8 ? recent.subList(0, 8) : recent);
        return res;
    }

    @Transactional(readOnly = true)
    public List<ChartPointResponse> getSalesChart(String range) {
        String mode = range == null ? "daily" : range.trim().toLowerCase();
        List<ChartPointResponse> points = new ArrayList<>();
        LocalDate today = LocalDate.now();

        if ("weekly".equals(mode)) {
            LocalDate currentWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            for (int i = 7; i >= 0; i--) {
                LocalDate ws = currentWeekStart.minusWeeks(i);
                LocalDate we = ws.plusWeeks(1);
                BigDecimal rev = saleRepository.sumRevenueBetween(ws.atStartOfDay(), we.atStartOfDay());
                long bottles = saleRepository.sumBottlesBetween(ws.atStartOfDay(), we.atStartOfDay());
                long tx = saleRepository.countBetween(ws.atStartOfDay(), we.atStartOfDay());
                points.add(new ChartPointResponse("Wk " + ws.format(DAY_LABEL), rev, bottles, tx));
            }
        } else if ("monthly".equals(mode)) {
            YearMonth current = YearMonth.now();
            for (int i = 11; i >= 0; i--) {
                YearMonth ym = current.minusMonths(i);
                LocalDateTime start = ym.atDay(1).atStartOfDay();
                LocalDateTime end = ym.plusMonths(1).atDay(1).atStartOfDay();
                BigDecimal rev = saleRepository.sumRevenueBetween(start, end);
                long bottles = saleRepository.sumBottlesBetween(start, end);
                long tx = saleRepository.countBetween(start, end);
                points.add(new ChartPointResponse(ym.format(MONTH_LABEL), rev, bottles, tx));
            }
        } else {
            for (int i = 13; i >= 0; i--) {
                LocalDate d = today.minusDays(i);
                LocalDateTime start = d.atStartOfDay();
                LocalDateTime end = d.plusDays(1).atStartOfDay();
                BigDecimal rev = saleRepository.sumRevenueBetween(start, end);
                long bottles = saleRepository.sumBottlesBetween(start, end);
                long tx = saleRepository.countBetween(start, end);
                points.add(new ChartPointResponse(d.format(DAY_LABEL), rev, bottles, tx));
            }
        }
        return points;
    }

    @Transactional(readOnly = true)
    public List<SalesAggregateResponse> getSalesByBrand(LocalDate fromDate, LocalDate toDate) {
        LocalDateTime from = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime to = toDate != null ? toDate.plusDays(1).atStartOfDay() : null;
        return saleItemRepository.aggregateByBrand(from, to).stream()
                .map(r -> new SalesAggregateResponse(
                        (Long) r[0], (String) r[1], null,
                        ((Number) r[2]).longValue(), 0, (BigDecimal) r[3]))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SalesAggregateResponse> getSalesByProduct(LocalDate fromDate, LocalDate toDate) {
        LocalDateTime from = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime to = toDate != null ? toDate.plusDays(1).atStartOfDay() : null;
        return saleItemRepository.aggregateByProduct(from, to).stream()
                .map(r -> new SalesAggregateResponse(
                        (Long) r[0], r[2] + " (" + r[3] + "ml)", (String) r[1],
                        ((Number) r[4]).longValue(), 0, (BigDecimal) r[5]))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SalesAggregateResponse> getSalesBySeller(LocalDate fromDate, LocalDate toDate) {
        LocalDateTime from = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime to = toDate != null ? toDate.plusDays(1).atStartOfDay() : null;
        return saleRepository.aggregateSalesBySeller(from, to).stream()
                .map(r -> new SalesAggregateResponse(
                        (Long) r[0], (String) r[1], (String) r[2],
                        ((Number) r[5]).longValue(), ((Number) r[4]).longValue(), (BigDecimal) r[6]))
                .toList();
    }

    @Transactional(readOnly = true)
    public byte[] exportSalesPdf(LocalDate fromDate, LocalDate toDate) {
        List<SaleResponse> sales = saleService.listSales(null, fromDate, toDate);
        BigDecimal totalRev = sales.stream()
                .map(SaleResponse::getTotalMrpAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long totalBottles = sales.stream().mapToLong(SaleResponse::getTotalBottles).sum();
        return PdfReportGenerator.generateSalesReport(
                shopSettingsService.getSettingsEntity(),
                fromDate, toDate, totalRev, totalBottles,
                sales, getSalesByBrand(fromDate, toDate), getSalesBySeller(fromDate, toDate));
    }

    @Transactional(readOnly = true)
    public byte[] exportSalesExcel(LocalDate fromDate, LocalDate toDate) {
        List<SaleResponse> sales = saleService.listSales(null, fromDate, toDate);
        BigDecimal totalRev = sales.stream()
                .map(SaleResponse::getTotalMrpAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long totalBottles = sales.stream().mapToLong(SaleResponse::getTotalBottles).sum();
        return ExcelReportGenerator.generateSalesExcel(
                totalRev, totalBottles, sales,
                getSalesByBrand(fromDate, toDate),
                getSalesByProduct(fromDate, toDate),
                getSalesBySeller(fromDate, toDate));
    }
}
