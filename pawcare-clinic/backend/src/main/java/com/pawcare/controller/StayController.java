package com.pawcare.controller;

import com.pawcare.dto.*;
import com.pawcare.service.StayService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stays")
public class StayController {
    private final StayService service;
    public StayController(StayService service) { this.service = service; }

    @GetMapping
    public List<StayView> list(@RequestParam(required = false) String petName,
                               @RequestParam(required = false) String status) {
        return service.list(petName, status);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StayView create(@RequestBody StayRequests.Create request) { return service.create(request); }

    @PostMapping("/{id}/cancel")
    public StayView cancel(@PathVariable long id) { return service.cancel(id); }

    @PostMapping("/{id}/reschedule")
    public RescheduleResponse reschedule(@PathVariable long id, @RequestBody StayRequests.Reschedule request) {
        return service.reschedule(id, request);
    }

    @GetMapping("/{id}/history")
    public List<HistoryView> history(@PathVariable long id) { return service.history(id); }

    @PostMapping("/{id}/complete")
    public StayView complete(@PathVariable long id, @RequestBody(required = false) StayRequests.Complete request) {
        return service.complete(id, request);
    }
}
