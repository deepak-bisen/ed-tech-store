package com.edustore.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "razorpay.webhook-secret=")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EdtechApiApplicationTests {
    @Autowired private MockMvc mockMvc;

	@Test
	void contextLoads() {
	}

    @Test
    void paymentCreationRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/payments/create-order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":21}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void libraryRequiresStudentAuthentication() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/library"))
                .andExpect(status().isForbidden());
    }

    @Test
    void chapterContentRequiresAuthenticationAndReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/chapters/1/content"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void chapterContentIsRestrictedToStudents() throws Exception {
        mockMvc.perform(get("/api/v1/chapters/1/content"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void chapterPdfManagementRejectsNonAdminUsers() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .multipart("/api/v1/admin/chapters/1/pdf")
                        .file(new MockMultipartFile("file", "notes.pdf", "application/pdf", "%PDF-1.4\n%%EOF".getBytes()))
                        .param("free", "false"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void catalogueMutationIsRestrictedToAdmins() throws Exception {
        mockMvc.perform(post("/api/v1/admin/catalog/boards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Board\",\"code\":\"B\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void catalogueRequestsValidateRequiredFields() throws Exception {
        mockMvc.perform(post("/api/v1/admin/catalog/boards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" \",\"code\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanViewOrders() throws Exception {
        mockMvc.perform(get("/api/v1/admin/orders"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminOrderFiltersAreAccepted() throws Exception {
        mockMvc.perform(get("/api/v1/admin/orders")
                        .param("from", "2026-11-01")
                        .param("to", "2026-11-30")
                        .param("orderStatus", "PAID")
                        .param("paymentStatus", "CAPTURED"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCannotViewAdminOrders() throws Exception {
        mockMvc.perform(get("/api/v1/admin/orders"))
                .andExpect(status().isForbidden());
    }

    @Test
    void webhookIsPublicButStillRequiresPaymentConfiguration() throws Exception {
        mockMvc.perform(post("/api/v1/payments/webhook")
                        .header("X-Razorpay-Signature", "not-a-real-signature")
                        .header("X-Razorpay-Event-Id", "evt_test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"event\":\"unknown.event\"}"))
                .andExpect(status().isServiceUnavailable());
    }
}
