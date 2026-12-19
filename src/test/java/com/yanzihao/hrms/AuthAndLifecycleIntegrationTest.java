package com.yanzihao.hrms;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndLifecycleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void loginAndReadDepartments() throws Exception {
        String token = login();
        mockMvc.perform(get("/api/departments/tree")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    void unauthenticatedRequestReturns401() throws Exception {
        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void onboardThenConfirmEmployee() throws Exception {
        String token = login();
        MvcResult departments = mockMvc.perform(get("/api/departments")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        List<Integer> deptIds = JsonPath.read(
                departments.getResponse().getContentAsString(StandardCharsets.UTF_8),
                "$.data[?(@.code == 'RD-BE')].id");
        int deptId = deptIds.get(0);

        String employeeNo = "T" + UUID.randomUUID().toString().substring(0, 8);
        String createBody = """
                {
                  "employeeNo": "%s",
                  "name": "测试员工",
                  "deptId": %d,
                  "position": "Java 开发工程师",
                  "email": "test@example.com",
                  "mobile": "13900000000",
                  "hireDate": "2026-12-19"
                }
                """.formatted(employeeNo, deptId);

        MvcResult created = mockMvc.perform(post("/api/employees")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("PROBATION"))
                .andReturn();
        Integer employeeId = JsonPath.read(
                created.getResponse().getContentAsString(StandardCharsets.UTF_8),
                "$.data.id");

        mockMvc.perform(post("/api/employees/" + employeeId + "/confirm")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
    }

    private String login() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return JsonPath.read(
                result.getResponse().getContentAsString(StandardCharsets.UTF_8),
                "$.data.token");
    }
}
