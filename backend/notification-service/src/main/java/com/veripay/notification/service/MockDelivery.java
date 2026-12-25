package com.veripay.notification.service;

import com.veripay.notification.model.Notice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class MockDelivery {
    private static final Logger LOG = LoggerFactory.getLogger(MockDelivery.class);

    public void deliver(Notice notice) {
        LOG.info("Local mock email/SMS to {}: {}", notice.userId(), notice.message());
    }
}
