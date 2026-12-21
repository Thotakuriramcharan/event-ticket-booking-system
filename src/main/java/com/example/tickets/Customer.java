package com.example.tickets;

import jakarta.persistence.*;

@Entity
@Table(name = "customers")
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false, length = 100)
    String name;

    @Column(nullable = false, unique = true, length = 254)
    String email;

    protected Customer() {}

    Customer(String name, String email) {
        this.name = name;
        this.email = email;
    }
}