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
    
    // 10 requests per 30 minutes (1800 seconds -> 10 / 1800 = 0.005556 tokens/sec) - used for url_shortener
    @RateLimit(capacity = 10, refillRatePerSecond = 0.005556)
    @GetMapping("/shorten-check")
    public String checkShortenLimit() {
        return "Allowed";
    }
}