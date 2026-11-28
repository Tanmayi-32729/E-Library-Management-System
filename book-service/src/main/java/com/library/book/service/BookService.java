package com.library.book.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.library.book.entity.Book;
import com.library.book.repository.BookRepository;

@Service
public class BookService {

    private final BookRepository bookRepository;

    public BookService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    public Book addBook(Book book) {
        if (book.getTitle() != null && book.getAuthor() != null) {
            Optional<Book> existing = bookRepository.findByTitleIgnoreCaseAndAuthorIgnoreCase(
                    book.getTitle().trim(), book.getAuthor().trim());
            if (existing.isPresent()) {
                Book existingBook = existing.get();
                existingBook.setAvailableCopies(existingBook.getAvailableCopies() + book.getAvailableCopies());
                return bookRepository.save(existingBook);
            }
        }
        return bookRepository.save(book);
    }

    public List<Book> getAllBooks() {
        return bookRepository.findAll();
    }

    public Book getBookById(Long id) {
        return bookRepository.findById(id).orElse(null);
    }

    public Book updateBook(Long id, Book book) {

        Book existingBook = bookRepository.findById(id).orElse(null);

        if (existingBook != null) {
            existingBook.setTitle(book.getTitle());
            existingBook.setAuthor(book.getAuthor());
            existingBook.setAvailableCopies(book.getAvailableCopies());

            return bookRepository.save(existingBook);
        }

        return null;
    }

    public void deleteBook(Long id) {
        bookRepository.deleteById(id);
    }

    public List<Book> searchBooks(String keyword) {
        return bookRepository
                .findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(
                        keyword, keyword);
    }
}