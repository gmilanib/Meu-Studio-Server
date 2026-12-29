package com.example.meustudio.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class FrontendController {
    @GetMapping("/")
    public String home() {
        return "redirect:/app/dashboard";
    }

    @GetMapping({"/app", "/app/**"})
    public String application() {
        return "forward:/index.html";
    }
}
