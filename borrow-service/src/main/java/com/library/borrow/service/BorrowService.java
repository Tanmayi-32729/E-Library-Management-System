package com.library.borrow.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.library.borrow.dto.BookResponse;
import com.library.borrow.dto.FineResponse;
import com.library.borrow.entity.Borrow;
import com.library.borrow.repository.BorrowRepository;

import jakarta.servlet.http.HttpServletRequest;

@Service
public class BorrowService {

    private final BorrowRepository borrowRepository;
    private final RestClient restClient;
    private final HttpServletRequest request;

    @Value("${book.service.url:http://book-service}")
    private String bookServiceUrl;

    @Value("${fine.service.url:http://fine-service}")
    private String fineServiceUrl;

    public BorrowService(
            BorrowRepository borrowRepository,
            RestClient restClient,
            HttpServletRequest request) {

        this.borrowRepository = borrowRepository;
        this.restClient = restClient;
        this.request = request;
    }

    private String getToken() {
        try {
            if (request != null) {
                String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
                if (authHeader != null && authHeader.startsWith("Bearer ")) {
                    return authHeader;
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public Borrow borrowBook(Long userId, Long bookId) {

        // Prevent duplicate concurrent active borrows for the same user and book
        List<Borrow> activeLoans = borrowRepository.findByUserIdAndBookIdAndReturnDateIsNull(userId, bookId);
        if (!activeLoans.isEmpty()) {
            throw new IllegalStateException("User already has an active loan for Book ID " + bookId + " (Borrow ID: " + activeLoans.get(0).getBorrowId() + ")");
        }

        String token = getToken();

        var getReq = restClient.get().uri(bookServiceUrl + "/books/" + bookId);
        if (token != null) {
            getReq.header(HttpHeaders.AUTHORIZATION, token);
        }

        BookResponse book = getReq.retrieve().body(BookResponse.class);

        if (book == null) {
            return null;
        }

        if (book.getAvailableCopies() <= 0) {
            throw new IllegalStateException("No available copies for book ID: " + bookId);
        }

        book.setAvailableCopies(book.getAvailableCopies() - 1);

        var putReq = restClient.put()
                .uri(bookServiceUrl + "/books/" + bookId)
                .body(book);
        if (token != null) {
            putReq.header(HttpHeaders.AUTHORIZATION, token);
        }
        putReq.retrieve().toBodilessEntity();

        Borrow borrow = new Borrow();
        borrow.setUserId(userId);
        borrow.setBookId(bookId);
        borrow.setIssueDate(LocalDate.now());
        borrow.setReturnDate(null);

        return borrowRepository.save(borrow);
    }

    public List<Borrow> getAllBorrows() {
        return borrowRepository.findAll();
    }

    public Borrow getBorrowById(Long borrowId) {
        return borrowRepository.findById(borrowId).orElse(null);
    }

    public Borrow returnBook(Long borrowId) {

        String token = getToken();

        Borrow borrow = borrowRepository.findById(borrowId).orElse(null);

        if (borrow == null) {
            return null;
        }

        if (borrow.getReturnDate() != null) {
            throw new IllegalStateException("Book was already returned on: " + borrow.getReturnDate());
        }

        var getReq = restClient.get().uri(bookServiceUrl + "/books/" + borrow.getBookId());
        if (token != null) {
            getReq.header(HttpHeaders.AUTHORIZATION, token);
        }

        BookResponse book = getReq.retrieve().body(BookResponse.class);

        if (book == null) {
            return null;
        }

        book.setAvailableCopies(book.getAvailableCopies() + 1);

        var putReq = restClient.put()
                .uri(bookServiceUrl + "/books/" + borrow.getBookId())
                .body(book);
        if (token != null) {
            putReq.header(HttpHeaders.AUTHORIZATION, token);
        }
        putReq.retrieve().toBodilessEntity();

        borrow.setReturnDate(LocalDate.now());

        Borrow savedBorrow = borrowRepository.save(borrow);

        try {
            String fineUrl = String.format("%s/fines/calculate?borrowId=%d&issueDate=%s&returnDate=%s",
                    fineServiceUrl,
                    savedBorrow.getBorrowId(),
                    savedBorrow.getIssueDate(),
                    savedBorrow.getReturnDate());

            var fineReq = restClient.post().uri(fineUrl);
            if (token != null) {
                fineReq.header(HttpHeaders.AUTHORIZATION, token);
            }
            fineReq.retrieve().body(FineResponse.class);
        } catch (Exception e) {
            System.err.println("Warning: Could not contact fine-service: " + e.getMessage());
        }

        return savedBorrow;
    }
}