package com.library.fine.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.library.fine.entity.Fine;
import com.library.fine.service.FineService;

@RestController
@RequestMapping("/fines")
public class FineController {

    private final FineService fineService;

    public FineController(FineService fineService) {
        this.fineService = fineService;
    }

    @PostMapping("/calculate")
    public ResponseEntity<Fine> calculateFine(
            @RequestParam Long borrowId,
            @RequestParam String issueDate,
            @RequestParam String returnDate) {

        LocalDate issue = LocalDate.parse(issueDate);
        LocalDate returned = LocalDate.parse(returnDate);

        Fine fine = fineService.calculateFine(
                borrowId,
                issue,
                returned);

        return ResponseEntity.ok(fine);
    }

    @GetMapping
    public List<Fine> getAllFines() {
        return fineService.getAllFines();
    }

    @GetMapping("/borrow/{borrowId}")
    public List<Fine> getFinesByBorrowId(@PathVariable Long borrowId) {
        return fineService.getFinesByBorrowId(borrowId);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Fine> getFineById(@PathVariable Long id) {
        Fine fine = fineService.getFineById(id);
        if (fine != null) {
            return ResponseEntity.ok(fine);
        }
        return ResponseEntity.notFound().build();
    }

    @PutMapping("/{id}/pay")
    public ResponseEntity<Fine> payFine(@PathVariable Long id) {
        Fine fine = fineService.payFine(id);
        if (fine != null) {
            return ResponseEntity.ok(fine);
        }
        return ResponseEntity.notFound().build();
    }
}