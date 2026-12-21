package com.example.tickets;

import org.springframework.data.jpa.repository.JpaRepository;

interface CustomerRepo extends JpaRepository<Customer, Long> {
}