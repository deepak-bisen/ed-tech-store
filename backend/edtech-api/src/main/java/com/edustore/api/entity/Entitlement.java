package com.edustore.api.entity;
import jakarta.persistence.*; import lombok.Getter; import lombok.Setter; import java.time.LocalDateTime;
@Getter @Setter @Entity @Table(name="entitlements", uniqueConstraints =
        @UniqueConstraint(name="uq_entitlements_order_item_chapter", columnNames={"order_item_id", "chapter_id"}))
public class Entitlement {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false) private User user;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="chapter_id",nullable=false) private Chapter chapter;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="product_id") private Product product;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="order_item_id") private OrderItem orderItem;
 @Column(name="grant_type",nullable=false,length=30) private String grantType;
 @Column(name="expires_at") private LocalDateTime expiresAt;
 @Column(name="is_active",nullable=false) private Boolean active=true;
 @Column(name="granted_at",nullable=false,updatable=false) private LocalDateTime grantedAt;
 @PrePersist void onCreate(){if(grantedAt==null)grantedAt=LocalDateTime.now();}
}
