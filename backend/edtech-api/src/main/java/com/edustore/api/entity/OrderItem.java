package com.edustore.api.entity;
import com.edustore.api.entity.enums.ProductType;
import jakarta.persistence.*;
import lombok.Getter; import lombok.Setter;
import java.time.LocalDateTime;
@Getter @Setter @Entity @Table(name="order_items")
public class OrderItem {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="order_id",nullable=false) private Order order;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="product_id",nullable=false) private Product product;
 @Column(name="product_title",nullable=false,length=200) private String productTitle;
 @Enumerated(EnumType.STRING) @Column(name="product_type",nullable=false,length=30) private ProductType productType;
 @Column(name="unit_price_paise",nullable=false) private Long unitPricePaise;
 @Column(nullable=false) private Integer quantity=1;
 @Column(name="created_at",nullable=false,updatable=false) private LocalDateTime createdAt;
 @PrePersist void onCreate(){createdAt=LocalDateTime.now();}
}
