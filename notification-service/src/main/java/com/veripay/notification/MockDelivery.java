package com.veripay.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
class MockDelivery {
    private static final Logger LOG = LoggerFactory.getLogger(MockDelivery.class);

    void deliver(Notice notice) {
        LOG.info("Local mock email/SMS to {}: {}", notice.userId(), notice.message());
    }
}
