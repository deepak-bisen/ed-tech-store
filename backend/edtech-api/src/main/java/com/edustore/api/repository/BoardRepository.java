package com.edustore.api.repository;

import com.edustore.api.entity.Board;
import com.edustore.api.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BoardRepository extends JpaRepository<Board, Long> {
    Optional<Board> findByCode(String code);

    Optional<Board> findByNameIgnoreCase(String name);

    Optional<Board> findByCodeIgnoreCase(String code);

    boolean existsByCode(String code);

    boolean existsByName(String name);

    List<Board> findByActiveTrue();

}
