package com.edustore.api.service;

import com.edustore.api.dto.catalog.SubjectResponse;
import com.edustore.api.entity.Subject;
import com.edustore.api.repository.SubjectRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SubjectService {

    private final SubjectRepository subjectRepository;

    @Autowired
    public SubjectService(SubjectRepository subjectRepository) {
        this.subjectRepository = subjectRepository;
    }

    @Transactional(readOnly = true)
    public List<SubjectResponse> getActiveSubjectsByClass(Long classId) {

        List<Subject> subjects =
                subjectRepository.findBySchoolClassIdAndActiveTrue(classId);

        return subjects.stream()
                .map(subject -> new SubjectResponse(
                        subject.getId(),
                        subject.getName(),
                        subject.getCode(),
                        subject.getDescription(),
                        subject.getSchoolClass().getId()
                ))
                .toList();
    }
}