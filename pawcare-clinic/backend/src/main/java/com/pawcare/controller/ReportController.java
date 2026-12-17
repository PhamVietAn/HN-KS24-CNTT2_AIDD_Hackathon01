package com.pawcare.controller;

import com.pawcare.dto.DailyReport;
import com.pawcare.service.ReportService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final ReportService service;
    public ReportController(ReportService service) { this.service = service; }

    @GetMapping("/daily")
    public DailyReport daily(@RequestParam String date) { return service.daily(date); }
}
