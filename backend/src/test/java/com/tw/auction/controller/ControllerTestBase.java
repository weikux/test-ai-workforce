package com.tw.auction.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.test.web.servlet.MockMvc;

public abstract class ControllerTestBase {

    @Autowired
    protected MockMvc mvc;

    @SpringBootApplication
    static class TestConfiguration {
    }
}
