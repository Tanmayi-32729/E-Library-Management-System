package com.library.fine.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;

import com.library.fine.entity.Fine;
import com.library.fine.repository.FineRepository;

@Service
public class FineService {

    private final FineRepository fineRepository;

    private static final int BORROWING_DAYS = 7;
    private static final double FINE_PER_DAY = 10.0;

    public FineService(FineRepository fineRepository) {
        this.fineRepository = fineRepository;
    }

    public Fine calculateFine(Long borrowId,
                              LocalDate issueDate,
                              LocalDate returnDate) {

        LocalDate dueDate = issueDate.plusDays(BORROWING_DAYS);

        long lateDays = 0;

        if (returnDate.isAfter(dueDate)) {
            lateDays = ChronoUnit.DAYS.between(dueDate, returnDate);
        }

        double amount = lateDays * FINE_PER_DAY;

        List<Fine> existingFines = fineRepository.findByBorrowId(borrowId);

        // Dynamic Fine Management: If returned on time, no fine is incurred.
        // If an unpaid fine was recorded earlier, dynamically delete it from the database.
        // Never persist 0-amount "NO FINE" records to keep the database clean and dynamic.
        if (amount <= 0) {
            if (!existingFines.isEmpty()) {
                Fine existing = existingFines.get(0);
                if (!"PAID".equalsIgnoreCase(existing.getStatus())) {
                    fineRepository.delete(existing);
                }
            }
            return new Fine(borrowId, 0.0, "NO FINE");
        }

        // Overdue Penalty: Persist or update the fine in the database
        Fine fine;
        if (!existingFines.isEmpty()) {
            fine = existingFines.get(0);
            if (!"PAID".equalsIgnoreCase(fine.getStatus())) {
                fine.setAmount(amount);
                fine.setStatus("UNPAID");
                return fineRepository.save(fine);
            }
            return fine;
        } else {
            fine = new Fine(borrowId, amount, "UNPAID");
            return fineRepository.save(fine);
        }
    }

    public List<Fine> getAllFines() {
        return fineRepository.findAll();
    }

    public List<Fine> getFinesByBorrowId(Long borrowId) {
        return fineRepository.findByBorrowId(borrowId);
    }

    public Fine getFineById(Long fineId) {
        return fineRepository.findById(fineId).orElse(null);
    }

    public Fine payFine(Long fineId) {
        Fine fine = fineRepository.findById(fineId).orElse(null);
        if (fine != null && "UNPAID".equalsIgnoreCase(fine.getStatus())) {
            fine.setStatus("PAID");
            return fineRepository.save(fine);
        }
        return fine;
    }
}