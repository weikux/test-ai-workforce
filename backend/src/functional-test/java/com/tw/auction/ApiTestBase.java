package com.tw.auction;

import com.tw.auction.configration.config.SpringApplicationContext;
import io.restassured.RestAssured;
import io.restassured.module.mockmvc.RestAssuredMockMvc;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.web.context.WebApplicationContext;

@ExtendWith(SpringExtension.class)
@SpringBootTest(classes = App.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class ApiTestBase {

    @LocalServerPort
    int port;

    @Autowired
    private TruncateDatabaseService truncateDatabaseService;

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private SpringApplicationContext springApplicationContext;

    @BeforeEach
    public void setup() {
        RestAssured.baseURI = "http://localhost";
        RestAssured.port = this.port;
        prepareData();
        springApplicationContext.setApplicationContext(webApplicationContext);
        RestAssuredMockMvc.enableLoggingOfRequestAndResponseIfValidationFails();
        RestAssuredMockMvc.webAppContextSetup(webApplicationContext);
    }

    private void prepareData() {
        try {
            truncateDatabaseService.truncateTable();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

