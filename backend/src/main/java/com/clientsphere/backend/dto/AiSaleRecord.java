package com.clientsphere.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AiSaleRecord(

        Long id,

        Long customerId,

        String productName,

        String category,

        Integer quantity,

        BigDecimal totalAmount,

        LocalDate saleDate

) {
}