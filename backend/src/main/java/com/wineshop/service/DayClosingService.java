package com.wineshop.service;

import com.wineshop.dto.request.DayClosingRequest;
import com.wineshop.dto.response.DayClosingResponse;
import com.wineshop.entity.DayClosing;
import com.wineshop.entity.Sale;
import com.wineshop.entity.User;
import com.wineshop.entity.enums.PaymentMethod;
import com.wineshop.exception.BadRequestException;
import com.wineshop.exception.ConflictException;
import com.wineshop.exception.ResourceNotFoundException;
import com.wineshop.repository.DayClosingRepository;
import com.wineshop.repository.SaleRepository;
import com.wineshop.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DayClosingService {

    private final DayClosingRepository dayClosingRepository;
    private final SaleRepository saleRepository;
    private final UserRepository userRepository;

    public DayClosingService(
            DayClosingRepository dayClosingRepository,
            SaleRepository saleRepository,
            UserRepository userRepository) {
        this.dayClosingRepository = dayClosingRepository;
        this.saleRepository = saleRepository;
        this.userRepository = userRepository;
    }

    /** Computes net expected Cash/UPI/Card totals for a date, accurately splitting SPLIT bills. */
    private BigDecimal[] computeExpectedTotals(LocalDate target) {
        LocalDateTime start = target.atStartOfDay();
        LocalDateTime end = target.plusDays(1).atStartOfDay();
        BigDecimal cash = BigDecimal.ZERO;
        BigDecimal upi = BigDecimal.ZERO;
        BigDecimal card = BigDecimal.ZERO;

        for (Sale s : saleRepository.findActiveSalesBetween(start, end)) {
            BigDecimal total = s.getTotalMrpAmount();
            BigDecimal refunded = s.getRefundedAmount() == null ? BigDecimal.ZERO : s.getRefundedAmount();
            BigDecimal net = total.subtract(refunded).max(BigDecimal.ZERO);
            if (net.compareTo(BigDecimal.ZERO) == 0 || total.compareTo(BigDecimal.ZERO) == 0) {
                continue;
            }
            if (s.getPaymentMethod() == PaymentMethod.SPLIT) {
                BigDecimal sc = s.getCashAmount() == null ? BigDecimal.ZERO : s.getCashAmount();
                BigDecimal su = s.getUpiAmount() == null ? BigDecimal.ZERO : s.getUpiAmount();
                BigDecimal ratio = net.divide(total, 6, RoundingMode.HALF_UP);
                BigDecimal netCash = sc.multiply(ratio).setScale(2, RoundingMode.HALF_UP);
                BigDecimal netUpi = su.multiply(ratio).setScale(2, RoundingMode.HALF_UP);
                BigDecimal netCard = net.subtract(netCash).subtract(netUpi).max(BigDecimal.ZERO);
                cash = cash.add(netCash);
                upi = upi.add(netUpi);
                card = card.add(netCard);
            } else if (s.getPaymentMethod() == PaymentMethod.CASH) {
                cash = cash.add(net);
            } else if (s.getPaymentMethod() == PaymentMethod.UPI) {
                upi = upi.add(net);
            } else {
                card = card.add(net);
            }
        }
        BigDecimal refunds = saleRepository.sumRefundsBetween(start, end).setScale(2, RoundingMode.HALF_UP);
        return new BigDecimal[]{
                cash.setScale(2, RoundingMode.HALF_UP),
                upi.setScale(2, RoundingMode.HALF_UP),
                card.setScale(2, RoundingMode.HALF_UP),
                refunds
        };
    }

    @Transactional(readOnly = true)
    public Map<String, Object> previewDay(LocalDate date) {
        LocalDate target = date != null ? date : LocalDate.now();
        BigDecimal[] totals = computeExpectedTotals(target);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("closingDate", target);
        map.put("expectedCash", totals[0]);
        map.put("expectedUpi", totals[1]);
        map.put("expectedCard", totals[2]);
        map.put("totalRefunds", totals[3]);
        map.put("totalExpectedSales", totals[0].add(totals[1]).add(totals[2]));
        map.put("alreadyClosed", dayClosingRepository.findByClosingDate(target).isPresent());
        return map;
    }

    @Transactional
    public DayClosingResponse closeDay(DayClosingRequest req, Long adminId) {
        if (dayClosingRepository.findByClosingDate(req.getClosingDate()).isPresent()) {
            throw new ConflictException("Day closing is already saved for " + req.getClosingDate() + ". Use Edit to correct it.");
        }
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found."));
        BigDecimal[] totals = computeExpectedTotals(req.getClosingDate());

        DayClosing dc = new DayClosing();
        dc.setClosingDate(req.getClosingDate());
        applyValues(dc, req, totals, admin);
        return DayClosingResponse.fromEntity(dayClosingRepository.save(dc));
    }

    @Transactional
    public DayClosingResponse updateClosing(Long id, DayClosingRequest req, Long adminId) {
        DayClosing dc = dayClosingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Day closing record not found."));
        if (req.getNotes() == null || req.getNotes().trim().isEmpty()) {
            throw new BadRequestException("Please enter a short reason for editing this closing.");
        }
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found."));
        BigDecimal[] totals = computeExpectedTotals(dc.getClosingDate());
        applyValues(dc, req, totals, admin);
        return DayClosingResponse.fromEntity(dayClosingRepository.save(dc));
    }

    private void applyValues(DayClosing dc, DayClosingRequest req, BigDecimal[] totals, User admin) {
        BigDecimal opening = req.getOpeningCash().setScale(2, RoundingMode.HALF_UP);
        BigDecimal countedCash = req.getCountedCash().setScale(2, RoundingMode.HALF_UP);
        BigDecimal settledUpi = req.getSettledUpi().setScale(2, RoundingMode.HALF_UP);
        BigDecimal settledCard = req.getSettledCard().setScale(2, RoundingMode.HALF_UP);

        dc.setOpeningCash(opening);
        dc.setExpectedCash(totals[0]);
        dc.setExpectedUpi(totals[1]);
        dc.setExpectedCard(totals[2]);
        dc.setTotalRefunds(totals[3]);
        dc.setCountedCash(countedCash);
        dc.setSettledUpi(settledUpi);
        dc.setSettledCard(settledCard);
        dc.setCashVariance(countedCash.subtract(opening.add(totals[0])));
        dc.setUpiVariance(settledUpi.subtract(totals[1]));
        dc.setCardVariance(settledCard.subtract(totals[2]));
        dc.setNotes(req.getNotes() != null ? req.getNotes().trim() : null);
        dc.setClosedBy(admin);
        dc.setClosedAt(LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public List<DayClosingResponse> listHistory() {
        return dayClosingRepository.findAllWithUserOrderByDateDesc().stream()
                .map(DayClosingResponse::fromEntity)
                .toList();
    }
}
