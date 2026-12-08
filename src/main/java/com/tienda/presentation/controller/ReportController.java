package com.tienda.presentation.controller;

import com.tienda.application.service.ReportService;
import com.tienda.domain.model.FrequentCustomer;
import com.tienda.domain.model.Product;
import com.tienda.domain.model.TopSellingProduct;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/active-products")
    public List<Product> activeProducts() {
        return reportService.activeProducts();
    }

    @GetMapping("/top-selling-products")
    public List<TopSellingProduct> topSellingProducts() {
        return reportService.topSellingProducts();
    }

    @GetMapping("/frequent-customers")
    public List<FrequentCustomer> frequentCustomers() {
        return reportService.frequentCustomers();
    }
}
