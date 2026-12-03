package com.chatapp.web.signup.otp;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class OtpServiceTest {
    private static final String EMAIL = "ada@example.com";
    private static final String CODE = "123456";

    private final OtpRepository repository = mock(OtpRepository.class);
    private final JavaMailSender mail = mock(JavaMailSender.class);
    private final OtpService service = new OtpService(repository, mail);

    @Test
    void persistsAndEmailsTheSameCodeWithAFiveMinuteExpiry() {
        var earliestExpiry = LocalDateTime.now().plusMinutes(5);

        service.sendOtpEmail(EMAIL);

        var record = ArgumentCaptor.forClass(OtpEntity.class);
        var message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(repository).save(record.capture());
        verify(mail).send(message.capture());
        assertThat(record.getValue().getEmail()).isEqualTo(EMAIL);
        assertThat(record.getValue().getOtp()).isNotBlank();
        assertThat(record.getValue().getAttempts()).isZero();
        assertThat(record.getValue().getExpiryTime()).isBetween(earliestExpiry, LocalDateTime.now().plusMinutes(5));
        assertThat(message.getValue().getTo()).containsExactly(EMAIL);
        assertThat(message.getValue().getText()).contains(record.getValue().getOtp());
    }

    @Test
    void resendingReusesTheRowAndResetsAttemptsAndExpiry() {
        var previousExpiry = LocalDateTime.now().minusMinutes(1);
        var record = existingOtp(previousExpiry, 2);

        service.sendOtpEmail(EMAIL);

        verify(repository).save(record);
        assertThat(record.getAttempts()).isZero();
        assertThat(record.getExpiryTime()).isAfter(previousExpiry);
    }

    @Test
    void acceptsAValidCode() {
        existingOtp(LocalDateTime.now().plusMinutes(1), 0);
        assertThat(service.verifyOtp(EMAIL, CODE)).isTrue();
    }

    @Test
    void rejectsAMissingCode() {
        assertThatThrownBy(() -> service.verifyOtp(EMAIL, CODE)).hasMessage("Otp not found for this user");
        verify(repository).findByEmail(EMAIL);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void rejectsAndDeletesAnExpiredCode() {
        var record = existingOtp(LocalDateTime.now().minusMinutes(1), 0);

        assertThatThrownBy(() -> service.verifyOtp(EMAIL, CODE)).hasMessage("OTP expired");
        verify(repository).delete(record);
    }

    @Test
    void rejectsAndDeletesTheCodeAfterThreeFailedAttempts() {
        var record = existingOtp(LocalDateTime.now().plusMinutes(1), 3);

        assertThatThrownBy(() -> service.verifyOtp(EMAIL, CODE)).hasMessage("Too many attempts");
        verify(repository).delete(record);
    }

    @Test
    void incrementsAndPersistsAttemptsForAnIncorrectCode() {
        var record = existingOtp(LocalDateTime.now().plusMinutes(1), 2);

        assertThatThrownBy(() -> service.verifyOtp(EMAIL, "654321")).hasMessage("Invalid OTP");
        assertThat(record.getAttempts()).isEqualTo(3);
        verify(repository).save(record);
    }

    private OtpEntity existingOtp(LocalDateTime expiry, int attempts) {
        var record = new OtpEntity();
        record.setEmail(EMAIL);
        record.setOtp(CODE);
        record.setExpiryTime(expiry);
        record.setAttempts(attempts);
        when(repository.findByEmail(EMAIL)).thenReturn(Optional.of(record));
        return record;
    }
}
