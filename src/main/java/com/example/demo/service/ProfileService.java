package com.example.demo.service;

import org.springframework.stereotype.Service;

@Service
public class ProfileService {

    public String getProfile() {
        return "田中さんのプロフィールです";
    }

}