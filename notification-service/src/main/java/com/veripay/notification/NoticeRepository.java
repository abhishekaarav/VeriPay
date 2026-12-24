package com.veripay.notification;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

interface NoticeRepository extends MongoRepository<Notice, String> {
    List<Notice> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable page);
}
