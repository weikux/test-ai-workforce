package com.tw.auction.usecase.service;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
public abstract class ServiceTestBase {

    @ComponentScan(basePackages = { "com.tw.auction.infrastructure" })
    static class TestConfiguration {
    }
}
