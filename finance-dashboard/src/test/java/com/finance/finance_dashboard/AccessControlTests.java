package com.finance.finance_dashboard;

import com.finance.finance_dashboard.service.JwtService;
import com.finance.finance_dashboard.model.RecordType;
import com.finance.finance_dashboard.model.Role;
import com.finance.finance_dashboard.model.User;
import com.finance.finance_dashboard.repository.FinancialRecordRepository;
import com.finance.finance_dashboard.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

@SpringBootTest
class AccessControlTests {

    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FinancialRecordRepository recordRepository;

    @Autowired
    private JwtService jwtService;

    @BeforeEach
    void resetDb() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .build();
        recordRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void disabledUserCannotUseExistingJwt() throws Exception {
        User disabledViewer = User.builder()
                .username("disabled_viewer")
                .password("irrelevant")
                .role(Role.VIEWER)
                .enabled(false)
                .build();
        userRepository.save(disabledViewer);

        String token = jwtService.generateToken(disabledViewer);

        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void analystCannotCreateRecords() throws Exception {
        User analyst = User.builder()
                .username("analyst_user")
                .password("irrelevant")
                .role(Role.ANALYST)
                .enabled(true)
                .build();
        userRepository.save(analyst);

        String token = jwtService.generateToken(analyst);

        String payload = "{"
                + "\"amount\":100.00,"
                + "\"type\":\"" + RecordType.INCOME.name() + "\","
                + "\"category\":\"Salary\","
                + "\"date\":\"" + LocalDate.now() + "\","
                + "\"notes\":\"test\""
                + "}";

        mockMvc.perform(post("/api/records")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden());
    }

    @Test
    void enabledViewerCanAccessDashboardSummary() throws Exception {
        User viewer = User.builder()
                .username("enabled_viewer")
                .password("irrelevant")
                .role(Role.VIEWER)
                .enabled(true)
                .build();
        userRepository.save(viewer);

        String token = jwtService.generateToken(viewer);

        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }
}

