package com.example.demo;


import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.example.demo.service.ProfileService;

@Controller
public class TeamController {

    private final ProfileService service;

    TeamController(ProfileService service) {
        this.service = service;
    }

    @GetMapping("/")
    public String index(Model model) {

        model.addAttribute("leaderMsg", "リーダーです");

        model.addAttribute("tanakaMsg", service.getProfile());

        return "index";
    }
}