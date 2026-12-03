package com.chatapp.web.signup.otp;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OtpControllerTest {
    private final OtpService service = mock(OtpService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new OtpController(service)).build();

    @Test
    void acceptsTheEmailAndRequestsACode() throws Exception {
        mvc.perform(post("/sendOtp").param("email", "ada@example.com"))
                .andExpect(status().isOk())
                .andExpect(content().string("OTP sent successfully"));

        verify(service).sendOtpEmail("ada@example.com");
    }

    @Test
    void returnsSuccessOrBadRequestAccordingToVerification() throws Exception {
        when(service.verifyOtp("ada@example.com", "123456")).thenReturn(true);

        mvc.perform(post("/verifyOtp").param("email", "ada@example.com").param("otp", "123456"))
                .andExpect(status().isOk());
        mvc.perform(post("/verifyOtp").param("email", "ada@example.com").param("otp", "654321"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Otp verification failed"));
    }
}
