package com.edustore.api.repository;

import com.edustore.api.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubjectRepository extends JpaRepository<Subject, Long> {

    List<Subject> findBySchoolClassId(Long classId);

    List<Subject> findBySchoolClassIdAndActiveTrue(Long classId);

    Optional<Subject> findBySchoolClassIdAndCode(
            Long classId,
            String code
    );

    Optional<Subject> findBySchoolClassIdAndCodeIgnoreCase(Long classId, String code);

    boolean existsBySchoolClassIdAndCode(
            Long classId,
            String code
    );

    boolean existsBySchoolClassId(Long classId);
}
