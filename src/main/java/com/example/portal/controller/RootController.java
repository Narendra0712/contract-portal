package com.example.portal.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Sends http://localhost:8080/ to the portal's landing page. */
@Controller
public class RootController {

    @GetMapping("/")
    public String root() {
        return "redirect:/Call_Center/";
    }
}
