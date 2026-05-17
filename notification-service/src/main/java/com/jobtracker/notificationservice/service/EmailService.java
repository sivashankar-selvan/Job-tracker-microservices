package com.jobtracker.notificationservice.service;

import com.jobtracker.notificationservice.events.JobEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    public void sendStatusChangedEmail(JobEvent event) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(event.getUserEmail());
            message.setSubject("Job Update: Your application at " + event.getCompanyName() + " has moved to " + event.getNewStatus());
            
            String body = String.format("""
                    Hi,
                    
                    Great news! Your application status has been updated.
                    
                    Company: %s
                    Role: %s
                    New Status: %s
                    
                    Keep it up! Log in to Job Tracker to view details.
                    
                    Best,
                    Job Tracker Team
                    """, event.getCompanyName(), event.getRole(), event.getNewStatus());
            
            message.setText(body);
            mailSender.send(message);
            log.info("Email sent to {} for {} - {}", event.getUserEmail(), event.getCompanyName(), event.getNewStatus());
        } catch (Exception e) {
            log.error("Failed to send status update email to {}", event.getUserEmail(), e);
            throw new RuntimeException("Email sending failed", e);
        }
    }

    public void sendReminderEmail(JobEvent event) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(event.getUserEmail());
            message.setSubject("Reminder: Follow up with " + event.getCompanyName());
            
            String body = String.format("""
                    Hi,
                    
                    This is your reminder to follow up with %s
                    for the role: %s
                    
                    Reminder Date: %s
                    
                    Log in to Job Tracker to update your status.
                    
                    Best,
                    Job Tracker Team
                    """, event.getCompanyName(), event.getRole(), event.getReminderDate());
            
            message.setText(body);
            mailSender.send(message);
            log.info("Reminder email sent to {} for {}", event.getUserEmail(), event.getCompanyName());
        } catch (Exception e) {
            log.error("Failed to send reminder email to {}", event.getUserEmail(), e);
            throw new RuntimeException("Email sending failed", e);
        }
    }
}
