package com.edustore.api.repository;

import com.edustore.api.dto.admin.AdminOrderResponse;
import com.edustore.api.entity.Order;
import com.edustore.api.entity.enums.OrderStatus;
import com.edustore.api.entity.enums.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order,Long> {
    List<Order> findByUserIdOrderByCreatedAtDesc(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select new com.edustore.api.dto.admin.AdminOrderResponse(
                o.id, u.email, o.createdAt, o.totalPaise, o.status, p.status, p.provider
            )
            from Order o
            join o.user u
            left join Payment p on p.order.id = o.id
                and p.id = (select max(p2.id) from Payment p2 where p2.order.id = o.id)
            where (:fromInclusive is null or o.createdAt >= :fromInclusive)
                and (:toExclusive is null or o.createdAt < :toExclusive)
                and (:orderStatus is null or o.status = :orderStatus)
                and (:paymentStatus is null or p.status = :paymentStatus)
            order by o.createdAt desc, o.id desc
            """)
    List<AdminOrderResponse> findAdminOrderRows(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive,
            @Param("orderStatus") OrderStatus orderStatus,
            @Param("paymentStatus") PaymentStatus paymentStatus
    );
}
