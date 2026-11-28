package com.insurance.notification_service;

import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    // Create notification
    public Notification createNotification(Notification notification) {
        return repository.save(notification);
    }

    // Get all notifications
    public List<Notification> getAllNotifications() {
        return repository.findAll();
    }

    // Get notification by ID
    public Notification getNotificationById(Long id) {
        return repository.findById(id).orElse(null);
    }

    // Get notifications by recipient email
    public List<Notification> getNotificationsByEmail(String email) {
        return repository.findByRecipientEmail(email);
    }

    // Update notification
    public Notification updateNotification(Long id, Notification updated) {
        Notification existing = repository.findById(id).orElse(null);

        if (existing == null) {
            return null;
        }

        existing.setRecipientEmail(updated.getRecipientEmail());
        existing.setMessage(updated.getMessage());
        existing.setType(updated.getType());
        existing.setStatus(updated.getStatus());

        return repository.save(existing);
    }

    // Delete notification
    public void deleteNotification(Long id) {
        repository.deleteById(id);
    }
}
