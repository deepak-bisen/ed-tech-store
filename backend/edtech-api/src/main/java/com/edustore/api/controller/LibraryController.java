package com.edustore.api.controller;

import com.edustore.api.dto.library.LibraryItemResponse;
import com.edustore.api.service.LibraryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/library")
public class LibraryController {
    private final LibraryService libraryService;

    public LibraryController(LibraryService libraryService) {
        this.libraryService = libraryService;
    }

    @GetMapping
    public List<LibraryItemResponse> getLibrary(Principal principal) {
        return libraryService.getLibrary(principal.getName());
    }
}