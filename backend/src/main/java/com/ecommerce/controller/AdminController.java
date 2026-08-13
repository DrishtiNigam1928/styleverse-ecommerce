package com.ecommerce.controller;

import com.ecommerce.dto.ApiResponse;
import com.ecommerce.service.AdminService;
import com.ecommerce.service.ExcelReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final ExcelReportService excelReportService;

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<AdminService.DashboardStats>> getDashboard() {
        return ResponseEntity.ok(ApiResponse.success(adminService.getDashboardStats()));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<AdminService.UserDTO>>> getAllUsers() {
        return ResponseEntity.ok(ApiResponse.success(adminService.getAllUsers()));
    }

    @GetMapping("/delivery-persons")
    public ResponseEntity<ApiResponse<List<AdminService.UserDTO>>> getDeliveryPersons() {
        return ResponseEntity.ok(ApiResponse.success(adminService.getDeliveryPersons()));
    }

    @PostMapping("/delivery-persons")
    public ResponseEntity<ApiResponse<AdminService.UserDTO>> createDeliveryPerson(
            @RequestBody AdminService.UserDTO request) {
        return ResponseEntity.ok(ApiResponse.success(
                adminService.createDeliveryPerson(request), "Delivery person created. Default password: Delivery@123"));
    }

    @PatchMapping("/users/{id}/toggle-status")
    public ResponseEntity<ApiResponse<Void>> toggleUserStatus(@PathVariable Long id) {
        adminService.toggleUserStatus(id);
        return ResponseEntity.ok(ApiResponse.success(null, "User status updated"));
    }

    @GetMapping("/reports/sales")
    public ResponseEntity<byte[]> downloadSalesReport() throws IOException {
        byte[] data = excelReportService.generateSalesReport();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(ContentDisposition.attachment().filename("sales-report.xlsx").build());
        return ResponseEntity.ok().headers(headers).body(data);
    }

    @GetMapping("/reports/inventory")
    public ResponseEntity<byte[]> downloadInventoryReport() throws IOException {
        byte[] data = excelReportService.generateInventoryReport();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(ContentDisposition.attachment().filename("inventory-report.xlsx").build());
        return ResponseEntity.ok().headers(headers).body(data);
    }
}
