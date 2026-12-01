package com.edustore.api.repository;

import com.edustore.api.entity.Entitlement;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface EntitlementRepository extends JpaRepository<Entitlement,Long> {
    List<Entitlement> findByUserIdAndActiveTrue(Long userId);
    List<Entitlement> findByUserIdAndChapterIdAndActiveTrue(Long userId,Long chapterId);
    List<Entitlement> findByOrderItemId(Long orderItemId);

    boolean existsByChapterId(Long chapterId);

    @Query("select e.expiresAt from Entitlement e where e.user.email = :email and e.chapter.id = :chapterId and e.active = true")
    List<LocalDateTime> findActiveEntitlementExpiryTimes(
            @Param("email") String email,
            @Param("chapterId") Long chapterId
    );

    @EntityGraph(attributePaths = {
            "chapter",
            "chapter.subject",
            "chapter.subject.schoolClass",
            "chapter.subject.schoolClass.board",
            "product"
    })
    @Query("select e from Entitlement e where e.user.email = :email and e.active = true order by e.grantedAt desc")
    List<Entitlement> findActiveLibraryByStudentEmail(@Param("email") String email);
}
