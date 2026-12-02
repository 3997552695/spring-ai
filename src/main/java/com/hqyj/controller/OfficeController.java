package com.hqyj.controller;

import com.hqyj.service.OfficeAgentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/office")
public class OfficeController {

    private final OfficeAgentService officeAgentService;

    public OfficeController(OfficeAgentService officeAgentService) {
        this.officeAgentService = officeAgentService;
    }

    @GetMapping(value = "/chat", produces = "text/event-stream;charset=UTF-8")
    public Flux<String> chat(@RequestParam String msg, @RequestParam String userId) {
        return officeAgentService.chat(msg, userId);
    }
}