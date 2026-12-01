package com.edustore.api.service;

import com.edustore.api.dto.catalog.ClassResponse;
import com.edustore.api.entity.SchoolClass;
import com.edustore.api.repository.SchoolClassRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ClassService {

    private final SchoolClassRepository schoolClassRepository;

    @Autowired
    public ClassService(SchoolClassRepository schoolClassRepository) {
        this.schoolClassRepository = schoolClassRepository;
    }

    @Transactional(readOnly = true)
    public List<ClassResponse> getActiveClassesByBoard(Long boardId) {

        List<SchoolClass> classes =
                schoolClassRepository.findByBoardIdAndActiveTrue(boardId);

        return classes.stream()
                .map(schoolClass -> new ClassResponse(
                        schoolClass.getId(),
                        schoolClass.getName(),
                        schoolClass.getClassNumber(),
                        schoolClass.getBoard().getId()
                ))
                .toList();
    }
}