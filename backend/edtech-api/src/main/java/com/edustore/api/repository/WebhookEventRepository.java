package com.edustore.api.repository;

import com.edustore.api.entity.WebhookEvent;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface WebhookEventRepository extends JpaRepository<WebhookEvent,Long> {
    Optional<WebhookEvent> findByProviderAndProviderEventId(String provider,String providerEventId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from WebhookEvent e where e.id = :id")
    Optional<WebhookEvent> findByIdForUpdate(@Param("id") Long id);
}
