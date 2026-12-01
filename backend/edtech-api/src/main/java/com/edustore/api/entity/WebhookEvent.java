package com.edustore.api.entity;
import jakarta.persistence.*; import lombok.Getter; import lombok.Setter; import java.time.LocalDateTime;
@Getter @Setter @Entity @Table(name="webhook_events", uniqueConstraints =
        @UniqueConstraint(name="uq_webhook_provider_event", columnNames={"provider", "provider_event_id"}))
public class WebhookEvent {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,length=30) private String provider="RAZORPAY";
 @Column(name="provider_event_id",length=150) private String providerEventId;
 @Column(name="event_type",nullable=false,length=100) private String eventType;
 @Column(nullable=false,columnDefinition="MEDIUMTEXT") private String payload;
 @Column(nullable=false) private Boolean processed=false;
 @Column(name="processing_error",length=1000) private String processingError;
 @Column(name="received_at",nullable=false,updatable=false) private LocalDateTime receivedAt;
 @Column(name="processed_at") private LocalDateTime processedAt;
 @PrePersist void onCreate(){receivedAt=LocalDateTime.now();}
}
