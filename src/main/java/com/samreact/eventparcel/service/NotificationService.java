package com.samreact.eventparcel.service;

import com.pusher.rest.Pusher;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class NotificationService {

    @Value("${pusher.app-id:}")
    private String appId;

    @Value("${pusher.key:}")
    private String key;

    @Value("${pusher.secret:}")
    private String secret;

    @Value("${pusher.cluster:eu}")
    private String cluster;

    private Pusher pusher;

    @PostConstruct
    public void init() {
        if (appId == null || appId.isBlank() || appId.startsWith("YOUR_")) {
            log.warn("Pusher not configured — real-time notifications disabled");
            return;
        }
        pusher = new Pusher(appId, key, secret);
        pusher.setCluster(cluster);
        pusher.setEncrypted(true);
        log.info("Pusher initialized — cluster: {}", cluster);
    }

    @Async
    public void notifyHostNewOrder(Long hostId, String eventTitle, String guestName, String orderCode, String amount) {
        if (pusher == null) return;

        Map<String, String> data = new HashMap<>();
        data.put("type", "new_order");
        data.put("eventTitle", eventTitle);
        data.put("guestName", guestName);
        data.put("orderCode", orderCode);
        data.put("amount", amount);
        trigger("host-" + hostId, "new-order", data);
    }

    @Async
    public void notifyHostRsvp(Long hostId, String eventTitle, String guestName, String status) {
        if (pusher == null) return;

        Map<String, String> data = new HashMap<>();
        data.put("type", "rsvp");
        data.put("eventTitle", eventTitle);
        data.put("guestName", guestName);
        data.put("status", status);
        trigger("host-" + hostId, "rsvp-update", data);
    }

    @Async
    public void notifyHostNewGuest(Long hostId, String eventTitle, String guestName) {
        if (pusher == null) return;

        Map<String, String> data = new HashMap<>();
        data.put("type", "new_guest");
        data.put("eventTitle", eventTitle);
        data.put("guestName", guestName);
        trigger("host-" + hostId, "new-guest", data);
    }

    private void trigger(String channel, String event, Map<String, String> data) {
        try {
            pusher.trigger(channel, event, data);
            log.info("Pusher event sent — channel: {}, event: {}", channel, event);
        } catch (Exception e) {
            log.error("Failed to send Pusher event: {}", e.getMessage());
        }
    }
}
