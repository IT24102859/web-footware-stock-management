package com.example.webfootware.service;

import com.example.webfootware.entity.*;
import com.example.webfootware.repository.PaymentRepository;
import com.example.webfootware.repository.SalesRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j @Component @Order(20) @RequiredArgsConstructor
public class SalesMigrationService implements ApplicationRunner {
    private final SalesRepository sales;
    private final PaymentRepository payments;
    @Override @Transactional public void run(ApplicationArguments args){int migrated=0;for(Sales sale:sales.findAll()){
        if(sale.getSaleStatus()==null)sale.setSaleStatus(sale.isReturned()?SaleStatus.PARTIALLY_RETURNED:SaleStatus.COMPLETED);
        if(sale.getPaymentStatus()==null)sale.setPaymentStatus(sale.isReturned()?PaymentStatus.PARTIALLY_REFUNDED:PaymentStatus.PAID);
        sales.save(sale);
        if(!payments.existsBySaleIdAndType(sale.getId(),PaymentType.SALE)){Payment p=new Payment();p.setSale(sale);p.setMethod(sale.getPaymentMethod());p.setType(PaymentType.SALE);p.setStatus(PaymentStatus.PAID);p.setAmount(sale.getFinalAmount());p.setProcessedBy(sale.getSalesAssistant());p.setProcessedAt(sale.getSaleDate());payments.save(p);migrated++;}
    }if(migrated>0)log.info("Migrated {} existing sales to persisted payment records",migrated);}
}
