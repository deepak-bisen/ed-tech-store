package com.edustore.api.service;

import com.edustore.api.dto.catalog.BoardResponse;
import com.edustore.api.entity.Board;
import com.edustore.api.repository.BoardRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BoardService {

    private final BoardRepository boardRepository;

    public BoardService(BoardRepository boardRepository) {
        this.boardRepository = boardRepository;
    }

    public List<BoardResponse> getActiveBoards() {
        List<Board> boards = boardRepository.findByActiveTrue();

        return boards.stream()
                .map(board -> new BoardResponse(
                        board.getId(),
                        board.getName(),
                        board.getCode(),
                        board.getDescription()
                ))
                .toList();
    }
}