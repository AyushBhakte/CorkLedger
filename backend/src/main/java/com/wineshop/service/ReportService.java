package com.wineshop.service;

import com.wineshop.dto.response.ChartPointResponse;
import com.wineshop.dto.response.DashboardStatsResponse;
import com.wineshop.dto.response.ExciseRegisterRowResponse;
import com.wineshop.dto.response.ProfitReportResponse;
import com.wineshop.dto.response.SaleResponse;
import com.wineshop.dto.response.SalesAggregateResponse;
import com.wineshop.dto.response.SellerDashboardResponse;
import com.wineshop.entity.Product;
import com.wineshop.entity.SaleItem;
import com.wineshop.entity.enums.AccountStatus;
import com.wineshop.entity.enums.BottleStatus;
import com.wineshop.entity.enums.MovementType;
import com.wineshop.entity.enums.TrackingMode;
import com.wineshop.repository.BottleRepository;
import com.wineshop.repository.BrandRepository;
import com.wineshop.repository.ProductRepository;
import com.wineshop.repository.SaleItemRepository;
import com.wineshop.repository.SaleRepository;
import com.wineshop.repository.StockMovementRepository;
import com.wineshop.util.ExcelReportGenerator;
import com.wineshop.util.PdfReportGenerator;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {

    private static final DateTimeFormatter DAY_LABEL = DateTimeFormatter.ofPattern("dd MMM");
    private static final DateTimeFormatter ISO_DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MMM yy");

    private final BrandRepository brandRepository;
    private final ProductRepository productRepository;
    private final BottleRepository bottleRepository;
    private final SaleRepository saleRepository;
    private final SaleItemRepository saleItemRepository;
    private final StockMovementRepository stockMovementRepository;
    private final InventoryService inventoryService;
    private final SaleService saleService;
    private final ShopSettingsService shopSettingsService;

    public ReportService(
            BrandRepository brandRepository,
            ProductRepository productRepository,
            BottleRepository bottleRepository,
            SaleRepository saleRepository,
            SaleItemRepository saleItemRepository,
            StockMovementRepository stockMovementRepository,
            InventoryService inventoryService,
            SaleService saleService,
            ShopSettingsService shopSettingsService) {
        this.brandRepository = brandRepository;
        this.productRepository = productRepository;
        this.bottleRepository = bottleRepository;
        this.saleRepository = saleRepository;
        this.saleItemRepository = saleItemRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.inventoryService = inventoryService;
        this.saleService = saleService;
        this.shopSettingsService = shopSettingsService;
    }

    @Transactional(readOnly = true)
    public DashboardStatsResponse getAdminDashboardStats() {
        DashboardStatsResponse stats = new DashboardStatsResponse();
        stats.setTotalBrands(brandRepository.countByStatus(AccountStatus.ACTIVE));
        stats.setTotalProducts(productRepository.countByStatus(AccountStatus.ACTIVE));

        long available = bottleRepository.countByStatus(BottleStatus.AVAILABLE) + productRepository.sumAllBulkQuantity();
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
        res.setTotalAvailableBottles(
                bottleRepository.countByStatus(BottleStatus.AVAILABLE) + productRepository.sumAllBulkQuantity());

        LocalDate today = LocalDate.now();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime tomorrowStart = today.plusDays(1).atStartOfDay();
        res.setTodayPersonalSales(saleRepository.sumRevenueBySellerBetween(sellerId, todayStart, tomorrowStart));
        res.setTodayPersonalBottles(saleRepository.sumBottlesBySellerBetween(sellerId, todayStart, tomorrowStart));
        res.setTodayPersonalTransactions(saleService.countSales(sellerId, todayStart, tomorrowStart));
        res.setRecentTransactions(saleService.recentSales(sellerId));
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
    public ProfitReportResponse getProfitReport(String groupBy, LocalDate fromDate, LocalDate toDate) {
        String mode = groupBy == null ? "day" : groupBy.trim().toLowerCase();
        LocalDateTime from = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime to = toDate != null ? toDate.plusDays(1).atStartOfDay() : null;
        List<SaleItem> sold = saleItemRepository.findSoldItemsForProfit(from, to);

        Map<String, long[]> unitMap = new LinkedHashMap<>();
        Map<String, BigDecimal[]> moneyMap = new LinkedHashMap<>();

        BigDecimal totalRev = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalCost = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        long totalUnits = 0;

        for (SaleItem si : sold) {
            int qty = si.getQuantity() == null ? 1 : si.getQuantity();
            BigDecimal rev = si.getLineMrp().setScale(2, RoundingMode.HALF_UP);
            BigDecimal cost = si.getLineCost().setScale(2, RoundingMode.HALF_UP);

            String key;
            if ("month".equals(mode)) {
                key = si.getSale().getCreatedAt().format(MONTH_LABEL);
            } else if ("brand".equals(mode)) {
                key = si.getProduct().getBrand().getName();
            } else {
                key = si.getSale().getCreatedAt().format(ISO_DAY);
            }

            unitMap.computeIfAbsent(key, k -> new long[]{0})[0] += qty;
            BigDecimal[] m = moneyMap.computeIfAbsent(key, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            m[0] = m[0].add(rev);
            m[1] = m[1].add(cost);

            totalUnits += qty;
            totalRev = totalRev.add(rev);
            totalCost = totalCost.add(cost);
        }

        List<ProfitReportResponse.ProfitRow> rows = new ArrayList<>();
        for (String key : unitMap.keySet()) {
            long u = unitMap.get(key)[0];
            BigDecimal rev = moneyMap.get(key)[0].setScale(2, RoundingMode.HALF_UP);
            BigDecimal cost = moneyMap.get(key)[1].setScale(2, RoundingMode.HALF_UP);
            BigDecimal profit = rev.subtract(cost).setScale(2, RoundingMode.HALF_UP);
            BigDecimal margin = rev.compareTo(BigDecimal.ZERO) > 0
                    ? profit.multiply(BigDecimal.valueOf(100)).divide(rev, 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            rows.add(new ProfitReportResponse.ProfitRow(key, u, rev, cost, profit, margin));
        }
        if ("brand".equals(mode)) {
            rows.sort((a, b) -> b.getProfit().compareTo(a.getProfit()));
        }

        BigDecimal grossProfit = totalRev.subtract(totalCost).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalMargin = totalRev.compareTo(BigDecimal.ZERO) > 0
                ? grossProfit.multiply(BigDecimal.valueOf(100)).divide(totalRev, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        return new ProfitReportResponse(mode, totalRev, totalCost, grossProfit, totalMargin, totalUnits, rows);
    }

    /** Draft general excise stock register (Opening + Received - Sold + Returned - Damaged = Closing). */
    @Transactional(readOnly = true)
    public List<ExciseRegisterRowResponse> getExciseDailyRegister(LocalDate date) {
        LocalDate target = date != null ? date : LocalDate.now();
        LocalDateTime dayStart = target.atStartOfDay();
        LocalDateTime dayEnd = target.plusDays(1).atStartOfDay();
        LocalDateTime nowEnd = LocalDateTime.now().plusDays(1);

        Map<Long, long[]> dayMov = new HashMap<>();
        for (Object[] row : stockMovementRepository.summarizeMovementsByProductBetween(dayStart, dayEnd)) {
            Long pid = (Long) row[0];
            if (pid == null) continue;
            MovementType t = (MovementType) row[1];
            long q = ((Number) row[2]).longValue();
            long[] arr = dayMov.computeIfAbsent(pid, k -> new long[5]); // [in, sale, return, dmg, adj]
            if (t == MovementType.STOCK_IN) arr[0] += q;
            else if (t == MovementType.SALE) arr[1] += q;
            else if (t == MovementType.RETURN_IN || t == MovementType.CANCEL_RESTORE) arr[2] += q;
            else if (t == MovementType.DAMAGED) arr[3] += q;
            else if (t == MovementType.ADJUSTMENT) arr[4] += q;
        }

        Map<Long, Long> netAfterDay = new HashMap<>();
        for (Object[] row : stockMovementRepository.summarizeMovementsByProductBetween(dayEnd, nowEnd)) {
            Long pid = (Long) row[0];
            if (pid == null) continue;
            MovementType t = (MovementType) row[1];
            long q = ((Number) row[2]).longValue();
            long delta = switch (t) {
                case STOCK_IN, RETURN_IN, CANCEL_RESTORE -> q;
                case SALE, DAMAGED -> -q;
                case ADJUSTMENT -> 0;
            };
            netAfterDay.merge(pid, delta, Long::sum);
        }

        List<Product> products = productRepository.searchProducts(null, null, AccountStatus.ACTIVE);
        Map<Long, long[]> qrCounts = new HashMap<>();
        for (Object[] row : bottleRepository.countGroupedByProductAndStatus()) {
            Long pid = (Long) row[0];
            if (row[1] == BottleStatus.AVAILABLE) {
                qrCounts.computeIfAbsent(pid, k -> new long[1])[0] = ((Number) row[2]).longValue();
            }
        }

        List<ExciseRegisterRowResponse> rows = new ArrayList<>();
        for (Product p : products) {
            long currentAvail = p.getTrackingMode() == TrackingMode.BULK_BARCODE
                    ? (p.getBulkQuantity() == null ? 0 : p.getBulkQuantity())
                    : qrCounts.getOrDefault(p.getId(), new long[]{0})[0];
            long closing = Math.max(0, currentAvail - netAfterDay.getOrDefault(p.getId(), 0L));
            long[] dm = dayMov.getOrDefault(p.getId(), new long[5]);
            long received = dm[0];
            long sold = dm[1];
            long returned = dm[2];
            long damaged = dm[3];
            long opening = Math.max(0, closing - received + sold - returned + damaged);
            BigDecimal liters = BigDecimal.valueOf(closing)
                    .multiply(BigDecimal.valueOf(p.getVolumeMl()))
                    .divide(BigDecimal.valueOf(1000), 3, RoundingMode.HALF_UP);

            rows.add(new ExciseRegisterRowResponse(
                    p.getId(), p.getBrand().getName(), p.getName(), p.getCategory(), p.getVolumeMl(),
                    opening, received, sold, returned, damaged, closing, liters));
        }
        return rows;
    }

    @Transactional(readOnly = true)
    public byte[] exportSalesPdf(LocalDate fromDate, LocalDate toDate) {
        List<SaleResponse> sales = saleService.listSales(null, fromDate, toDate);
        BigDecimal totalRev = sales.stream()
                .map(SaleResponse::getNetMrpAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long totalBottles = sales.stream()
                .filter(s -> s.getStatus() != com.wineshop.entity.enums.SaleStatus.CANCELLED)
                .mapToLong(SaleResponse::getTotalBottles).sum();
        return PdfReportGenerator.generateSalesReport(
                shopSettingsService.getSettingsEntity(),
                fromDate, toDate, totalRev, totalBottles,
                sales, getSalesByBrand(fromDate, toDate), getSalesBySeller(fromDate, toDate));
    }

    @Transactional(readOnly = true)
    public byte[] exportSalesExcel(LocalDate fromDate, LocalDate toDate) {
        List<SaleResponse> sales = saleService.listSales(null, fromDate, toDate);
        BigDecimal totalRev = sales.stream()
                .map(SaleResponse::getNetMrpAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long totalBottles = sales.stream()
                .filter(s -> s.getStatus() != com.wineshop.entity.enums.SaleStatus.CANCELLED)
                .mapToLong(SaleResponse::getTotalBottles).sum();
        return ExcelReportGenerator.generateSalesExcel(
                totalRev, totalBottles, sales,
                getSalesByBrand(fromDate, toDate),
                getSalesByProduct(fromDate, toDate),
                getSalesBySeller(fromDate, toDate));
    }
}
