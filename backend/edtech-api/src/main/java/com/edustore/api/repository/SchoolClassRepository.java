package com.edustore.api.repository;

import com.edustore.api.entity.SchoolClass;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SchoolClassRepository extends JpaRepository<SchoolClass, Long> {

    List<SchoolClass> findByBoardId(Long boardId);

    List<SchoolClass> findByBoardIdAndActiveTrue(Long boardId);

    Optional<SchoolClass> findByBoardIdAndClassNumber(
            Long boardId,
            Integer classNumber
    );

    boolean existsByBoardIdAndClassNumber(
            Long boardId,
            Integer classNumber
    );

    boolean existsByBoardId(Long boardId);
}
