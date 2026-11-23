package com.garagemanager.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Payment(int id, BigDecimal amount, PaymentMethod method, LocalDate paidAt, String authorName) {}
