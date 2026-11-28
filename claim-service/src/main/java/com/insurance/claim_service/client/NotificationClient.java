
package com.insurance.claim_service.client;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class NotificationClient {

    private final RestClient restClient;

    public NotificationClient(
            @LoadBalanced RestClient.Builder restClientBuilder) {

        this.restClient = restClientBuilder
                .baseUrl("http://notification-service")
                .build();
    }

    public void createNotification(
            String recipientEmail,
            String message,
            String type) {

        String jsonBody = """
                {
                    "recipientEmail": "%s",
                    "message": "%s",
                    "type": "%s"
                }
                """.formatted(recipientEmail, message, type);

        restClient.post()
                .uri("/notifications")
                .contentType(MediaType.APPLICATION_JSON)
                .body(jsonBody)
                .retrieve()
                .toBodilessEntity();
    }
}
