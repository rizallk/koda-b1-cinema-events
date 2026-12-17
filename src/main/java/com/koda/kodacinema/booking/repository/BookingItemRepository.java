package com.koda.kodacinema.booking.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.koda.kodacinema.booking.model.BookingItem;

public interface BookingItemRepository extends JpaRepository<BookingItem, Long> {
}