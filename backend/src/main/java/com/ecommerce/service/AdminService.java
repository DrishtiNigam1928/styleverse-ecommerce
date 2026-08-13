package com.ecommerce.service;

import com.ecommerce.entity.User;
import com.ecommerce.enums.OrderStatus;
import com.ecommerce.enums.Role;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.*;
import lombok.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public interface AdminService {
    DashboardStats getDashboardStats();
    List<UserDTO> getAllUsers();
    List<UserDTO> getDeliveryPersons();
    UserDTO createDeliveryPerson(UserDTO request);
    void toggleUserStatus(Long userId);

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    class DashboardStats {
        private long totalProducts;
        private long totalOrders;
        private long totalCustomers;
        private long totalDeliveryPersons;
        private BigDecimal totalRevenue;
        private BigDecimal revenueThisMonth;
        private long ordersThisMonth;
        private long pendingOrders;
        private long processingOrders;
        private long deliveredOrders;
        private long cancelledOrders;
        private Map<String, Long> ordersByStatus;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    class UserDTO {
        private Long id;
        private String name;
        private String email;
        private String phone;
        private Role role;
        private Boolean active;
        private LocalDateTime createdAt;
    }
}

@Service
@RequiredArgsConstructor
@Transactional
class AdminServiceImpl implements AdminService {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public DashboardStats getDashboardStats() {
        LocalDateTime monthStart = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0);

        Map<String, Long> byStatus = orderRepository.findAll().stream()
                .collect(Collectors.groupingBy(o -> o.getStatus().name(), Collectors.counting()));

        return DashboardStats.builder()
                .totalProducts(productRepository.countByActiveTrue())
                .totalOrders(orderRepository.count())
                .totalCustomers(userRepository.findByRole(Role.CUSTOMER).size())
                .totalDeliveryPersons(userRepository.findByRole(Role.DELIVERY_PERSON).size())
                .totalRevenue(orderRepository.getTotalRevenue() != null ? orderRepository.getTotalRevenue() : BigDecimal.ZERO)
                .revenueThisMonth(orderRepository.getRevenueFromDate(monthStart) != null ? orderRepository.getRevenueFromDate(monthStart) : BigDecimal.ZERO)
                .ordersThisMonth(orderRepository.countOrdersFromDate(monthStart))
                .pendingOrders(byStatus.getOrDefault(OrderStatus.PENDING.name(), 0L))
                .processingOrders(byStatus.getOrDefault(OrderStatus.PROCESSING.name(), 0L))
                .deliveredOrders(byStatus.getOrDefault(OrderStatus.DELIVERED.name(), 0L))
                .cancelledOrders(byStatus.getOrDefault(OrderStatus.CANCELLED.name(), 0L))
                .ordersByStatus(byStatus)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDTO> getAllUsers() {
        return userRepository.findAll().stream().map(this::mapToDTO).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDTO> getDeliveryPersons() {
        return userRepository.findByRole(Role.DELIVERY_PERSON).stream()
                .map(this::mapToDTO).collect(Collectors.toList());
    }

    @Override
    public UserDTO createDeliveryPerson(UserDTO request) {
        User user = User.builder()
                .name(request.getName()).email(request.getEmail())
                .password(passwordEncoder.encode("Delivery@123"))
                .phone(request.getPhone()).role(Role.DELIVERY_PERSON).active(true).build();
        return mapToDTO(userRepository.save(user));
    }

    @Override
    public void toggleUserStatus(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        user.setActive(!user.isActive());
        userRepository.save(user);
    }

    private UserDTO mapToDTO(User u) {
        return UserDTO.builder()
                .id(u.getId()).name(u.getName()).email(u.getEmail())
                .phone(u.getPhone()).role(u.getRole()).active(u.isActive())
                .createdAt(u.getCreatedAt()).build();
    }
}
