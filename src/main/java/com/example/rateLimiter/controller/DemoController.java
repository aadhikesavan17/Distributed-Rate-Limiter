package com.example.rateLimiter.controller;

import com.example.rateLimiter.annotation.RateLimit;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class DemoController {

    @RateLimit(capacity = 5, refillRatePerSecond = 0.5)
    @GetMapping("/test")
    public String testEndpoint() {
        return "Request Allowed! Welcome to the API.";
    }
}