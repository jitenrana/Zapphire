package com.zaphire2.notificationservice.listener;

import com.zaphire2.notificationservice.event.ApplicationStatusEvent;
import com.zaphire2.notificationservice.service.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationListenerTest {

    @Mock
    private EmailService emailService;

    @InjectMocks
    private NotificationListener notificationListener;

    private ApplicationStatusEvent mockEvent;

    @BeforeEach
    void setUp() {
        mockEvent = new ApplicationStatusEvent(
                1L,
                "diya@gmail.com",
                "Diya",
                "Java Developer",
                "ZapHire",
                "APPLIED",
                null);
    }

    @Test
    void handleEvent_SendsApplicationReceived_WhenStatusApplied() {
        notificationListener
                .handleApplicationStatusEvent(mockEvent);

        verify(emailService, times(1))
                .sendApplicationReceived(
                        "diya@gmail.com",
                        "Diya",
                        "Java Developer",
                        1L);
        verify(emailService, never())
                .sendStatusUpdate(any(), any(), any(),
                        any(), any(), any());
    }

    @Test
    void handleEvent_SendsStatusUpdate_WhenStatusShortlisted() {
        mockEvent.setStatus("SHORTLISTED");
        mockEvent.setAdminRemarks("Good profile");

        notificationListener
                .handleApplicationStatusEvent(mockEvent);

        verify(emailService, times(1))
                .sendStatusUpdate(
                        "diya@gmail.com",
                        "Diya",
                        "Java Developer",
                        "SHORTLISTED",
                        "Good profile",
                        1L);
        verify(emailService, never())
                .sendApplicationReceived(any(), any(), any(), any());
    }

    @Test
    void handleEvent_SendsStatusUpdate_WhenStatusRejected() {
        mockEvent.setStatus("REJECTED");
        mockEvent.setAdminRemarks("Not enough experience");

        notificationListener
                .handleApplicationStatusEvent(mockEvent);

        verify(emailService, times(1))
                .sendStatusUpdate(
                        "diya@gmail.com",
                        "Diya",
                        "Java Developer",
                        "REJECTED",
                        "Not enough experience",
                        1L);
    }

    @Test
    void handleEvent_SendsStatusUpdate_WhenStatusHired() {
        mockEvent.setStatus("HIRED");
        mockEvent.setAdminRemarks("Welcome to ZapCom!");

        notificationListener
                .handleApplicationStatusEvent(mockEvent);

        verify(emailService, times(1))
                .sendStatusUpdate(
                        "diya@gmail.com",
                        "Diya",
                        "Java Developer",
                        "HIRED",
                        "Welcome to ZapCom!",
                        1L);
    }

    @Test
    void handleEvent_SendsStatusUpdate_WhenStatusUnderReview() {
        mockEvent.setStatus("UNDER_REVIEW");

        notificationListener
                .handleApplicationStatusEvent(mockEvent);

        verify(emailService, times(1))
                .sendStatusUpdate(
                        "diya@gmail.com",
                        "Diya",
                        "Java Developer",
                        "UNDER_REVIEW",
                        null,
                        1L);
    }

    @Test
    void handleEvent_DoesNotThrow_WhenEmailServiceFails() {
        doThrow(new RuntimeException("SMTP error"))
                .when(emailService)
                .sendApplicationReceived(any(), any(), any(), any());

        notificationListener
                .handleApplicationStatusEvent(mockEvent);

        verify(emailService, times(1))
                .sendApplicationReceived(any(), any(), any(), any());
    }
}
