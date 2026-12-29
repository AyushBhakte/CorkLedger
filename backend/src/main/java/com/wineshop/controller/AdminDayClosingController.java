package com.wineshop.controller;

import com.wineshop.dto.request.DayClosingRequest;
import com.wineshop.dto.response.DayClosingResponse;
import com.wineshop.security.SecurityUtils;
import com.wineshop.service.DayClosingService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/day-closing")
public class AdminDayClosingController {

    private final DayClosingService dayClosingService;

    public AdminDayClosingController(DayClosingService dayClosingService) {
        this.dayClosingService = dayClosingService;
    }

    @GetMapping("/preview")
    public Map<String, Object> preview(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return dayClosingService.previewDay(date);
    }

    @GetMapping
    public List<DayClosingResponse> history() {
        return dayClosingService.listHistory();
    }

    @PostMapping
    public ResponseEntity<DayClosingResponse> closeDay(@Valid @RequestBody DayClosingRequest request) {
        Long adminId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED).body(dayClosingService.closeDay(request, adminId));
    }

    @PutMapping("/{id}")
    public DayClosingResponse editClosing(
            @PathVariable Long id, @Valid @RequestBody DayClosingRequest request) {
        Long adminId = SecurityUtils.getCurrentUser().getId();
        return dayClosingService.updateClosing(id, request, adminId);
    }
}
