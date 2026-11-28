package com.library.borrow.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.library.borrow.entity.Borrow;
import com.library.borrow.service.BorrowService;

@RestController
@RequestMapping("/borrows")
public class BorrowController {

    private final BorrowService borrowService;

    public BorrowController(BorrowService borrowService) {
        this.borrowService = borrowService;
    }

    @PostMapping
    public ResponseEntity<?> borrowBook(
            @RequestParam Long userId,
            @RequestParam Long bookId) {

        try {
            Borrow borrow = borrowService.borrowBook(userId, bookId);
            if (borrow == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "Book not found or failed to process borrow"));
            }
            return ResponseEntity.ok(borrow);
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping
    public List<Borrow> getAllBorrows() {
        return borrowService.getAllBorrows();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Borrow> getBorrowById(@PathVariable Long id) {
        Borrow borrow = borrowService.getBorrowById(id);
        if (borrow != null) {
            return ResponseEntity.ok(borrow);
        }
        return ResponseEntity.notFound().build();
    }

    @PostMapping("/{borrowId}/return")
    public ResponseEntity<?> returnBook(@PathVariable Long borrowId) {
        try {
            Borrow borrow = borrowService.returnBook(borrowId);
            if (borrow == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(borrow);
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }
}