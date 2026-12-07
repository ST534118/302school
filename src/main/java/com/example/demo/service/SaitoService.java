package com.example.demo.service;
import org.springframework.stereotype.Service;

@Service
public class SaitoService {
    public String getProfile() {
        return "メンバーの齊藤です！趣味はドライブ（助手席）です。";
    }
}