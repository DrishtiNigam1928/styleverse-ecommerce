package com.ecommerce.service.impl;

import com.ecommerce.dto.AddressDTO;
import com.ecommerce.dto.OrderDTO;
import com.ecommerce.entity.*;
import com.ecommerce.enums.OrderStatus;
import com.ecommerce.enums.PaymentStatus;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.*;
import com.ecommerce.service.CartService;
import com.ecommerce.service.EmailService;
import com.ecommerce.service.OrderService;
import com.razorpay.RazorpayClient;
import lombok.RequiredArgsConstructor;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final CartRepository cartRepository;
    private final CouponRepository couponRepository;
    private final OrderTrackingRepository trackingRepository;
    private final CartService cartService;
    private final EmailService emailService;

    @Value("${razorpay.key.id}")
    private String razorpayKeyId;

    @Value("${razorpay.key.secret}")
    private String razorpaySecret;

    @Override
    public Map<String, Object> placeOrder(Long userId, OrderDTO.PlaceOrderRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        // Get cart
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new BadRequestException("Cart is empty"));
        if (cart.getItems().isEmpty()) throw new BadRequestException("Cart is empty");

        // Get address
        Address address = user.getAddresses().stream()
                .filter(a -> a.getId().equals(request.getAddressId()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));

        // Calculate totals
        BigDecimal subtotal = cart.getItems().stream()
                .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal discount = BigDecimal.ZERO;
        Coupon coupon = null;
        if (request.getCouponCode() != null && !request.getCouponCode().isBlank()) {
            coupon = couponRepository.findByCodeAndActiveTrue(request.getCouponCode())
                    .orElseThrow(() -> new BadRequestException("Invalid or expired coupon"));
            if (coupon.getMinOrderAmount() != null && subtotal.compareTo(coupon.getMinOrderAmount()) < 0) {
                throw new BadRequestException("Minimum order amount ₹" + coupon.getMinOrderAmount() + " required");
            }
            if ("PERCENTAGE".equals(coupon.getDiscountType())) {
                discount = subtotal.multiply(coupon.getDiscountValue()).divide(BigDecimal.valueOf(100));
                if (coupon.getMaxDiscountAmount() != null && discount.compareTo(coupon.getMaxDiscountAmount()) > 0) {
                    discount = coupon.getMaxDiscountAmount();
                }
            } else {
                discount = coupon.getDiscountValue();
            }
        }

        BigDecimal deliveryCharge = subtotal.compareTo(new BigDecimal("499")) >= 0 ? BigDecimal.ZERO : new BigDecimal("49");
        BigDecimal total = subtotal.subtract(discount).add(deliveryCharge);

        // Build order
        String orderNumber = "SV" + System.currentTimeMillis();
        Order order = Order.builder()
                .orderNumber(orderNumber).user(user).shippingAddress(address)
                .subtotal(subtotal).discount(discount).deliveryCharge(deliveryCharge)
                .totalAmount(total).status(OrderStatus.PENDING)
                .paymentStatus(PaymentStatus.PENDING)
                .paymentMethod(request.getPaymentMethod())
                .estimatedDelivery(LocalDateTime.now().plusDays(5))
                .build();

        // Add items
        List<OrderItem> orderItems = cart.getItems().stream().map(cartItem -> {
            String imgUrl = cartItem.getProduct().getImages().stream()
                    .filter(ProductImage::isPrimary).findFirst()
                    .map(ProductImage::getImageUrl).orElse("");
            return OrderItem.builder()
                    .order(order).product(cartItem.getProduct())
                    .productName(cartItem.getProduct().getName())
                    .productImage(imgUrl).size(cartItem.getSize())
                    .quantity(cartItem.getQuantity()).price(cartItem.getPrice())
                    .totalPrice(cartItem.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity())))
                    .build();
        }).collect(Collectors.toList());
        order.setItems(orderItems);

        // Deduct stock
        cart.getItems().forEach(cartItem -> {
            cartItem.getProduct().getSizes().stream()
                    .filter(s -> s.getSize().equalsIgnoreCase(cartItem.getSize()))
                    .findFirst().ifPresent(s -> {
                        if (s.getStock() < cartItem.getQuantity())
                            throw new BadRequestException("Insufficient stock for: " + cartItem.getProduct().getName());
                        s.setStock(s.getStock() - cartItem.getQuantity());
                    });
        });

        Order saved = orderRepository.save(order);

        // Tracking entry
        trackingRepository.save(OrderTracking.builder()
                .order(saved).status(OrderStatus.PENDING)
                .message("Order placed successfully").build());

        // Update coupon usage
        if (coupon != null) {
            coupon.setUsedCount(coupon.getUsedCount() + 1);
            couponRepository.save(coupon);
        }

        // Clear cart
        cart.getItems().clear();
        cartRepository.save(cart);

        Map<String, Object> response = new HashMap<>();
        response.put("orderId", saved.getId());
        response.put("orderNumber", saved.getOrderNumber());
        response.put("totalAmount", saved.getTotalAmount());

        // Razorpay order for online payment
        if ("RAZORPAY".equals(request.getPaymentMethod())) {
            try {
                RazorpayClient rzpClient = new RazorpayClient(razorpayKeyId, razorpaySecret);
                JSONObject options = new JSONObject();
                options.put("amount", total.multiply(BigDecimal.valueOf(100)).intValue());
                options.put("currency", "INR");
                options.put("receipt", orderNumber);
                com.razorpay.Order rzpOrder = rzpClient.orders.create(options);
                saved.setRazorpayOrderId(rzpOrder.get("id").toString());
                orderRepository.save(saved);
                response.put("razorpayOrderId", rzpOrder.get("id").toString());
            } catch (Exception e) {
                throw new RuntimeException("Payment initiation failed: " + e.getMessage());
            }
        } else {
            // COD - confirm immediately
            saved.setStatus(OrderStatus.CONFIRMED);
            saved.setPaymentStatus(PaymentStatus.PENDING);
            orderRepository.save(saved);
            emailService.sendOrderConfirmation(saved);
        }

        return response;
    }

    @Override
    public OrderDTO verifyPaymentAndConfirm(OrderDTO.PaymentVerifyRequest request) {
        Order order = orderRepository.findById(request.getOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order", request.getOrderId()));
        try {
            String data = request.getRazorpayOrderId() + "|" + request.getRazorpayPaymentId();
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(razorpaySecret.getBytes(), "HmacSHA256"));
            byte[] hash = mac.doFinal(data.getBytes());
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) hex.append(String.format("%02x", b));
            String generated = hex.toString();

            if (!generated.equals(request.getRazorpaySignature()))
                throw new BadRequestException("Payment verification failed");

            order.setRazorpayPaymentId(request.getRazorpayPaymentId());
            order.setRazorpaySignature(request.getRazorpaySignature());
            order.setPaymentStatus(PaymentStatus.PAID);
            order.setStatus(OrderStatus.CONFIRMED);
            Order saved = orderRepository.save(order);
            trackingRepository.save(OrderTracking.builder()
                    .order(saved).status(OrderStatus.CONFIRMED)
                    .message("Payment confirmed. Order is being processed.").build());
            emailService.sendOrderConfirmation(saved);
            return mapToDTO(saved);
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Payment processing error: " + e.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public OrderDTO getOrderById(Long orderId) {
        return mapToDTO(orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId)));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderDTO> getOrdersByUser(Long userId, Pageable pageable) {
        return orderRepository.findByUserId(userId, pageable).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderDTO> getAllOrders(Pageable pageable) {
        return orderRepository.findAll(pageable).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderDTO> getOrdersByStatus(OrderStatus status, Pageable pageable) {
        return orderRepository.findByStatus(status, pageable).map(this::mapToDTO);
    }

    @Override
    public OrderDTO updateOrderStatus(Long orderId, OrderStatus status, String message, String location) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        order.setStatus(status);
        if (status == OrderStatus.DELIVERED) order.setPaymentStatus(PaymentStatus.PAID);
        Order saved = orderRepository.save(order);
        trackingRepository.save(OrderTracking.builder()
                .order(saved).status(status).message(message).location(location).build());
        emailService.sendOrderStatusUpdate(saved, message);
        return mapToDTO(saved);
    }

    @Override
    public OrderDTO assignDeliveryPerson(Long orderId, Long deliveryPersonId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        User deliveryPerson = userRepository.findById(deliveryPersonId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery person", deliveryPersonId));
        order.setDeliveryPerson(deliveryPerson);
        Order saved = orderRepository.save(order);
        emailService.sendDeliveryAssignment(saved);
        return mapToDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderDTO> getDeliveryPersonOrders(Long deliveryPersonId) {
        return orderRepository.findByDeliveryPersonId(deliveryPersonId).stream()
                .map(this::mapToDTO).collect(Collectors.toList());
    }

    @Override
    public OrderDTO updateDeliveryLocation(Long orderId, Double latitude, Double longitude, String location) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        trackingRepository.save(OrderTracking.builder()
                .order(order).status(order.getStatus())
                .message("Delivery in progress").location(location)
                .latitude(latitude).longitude(longitude).build());
        return mapToDTO(order);
    }

    @Override
    public void cancelOrder(Long orderId, Long userId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        if (!order.getUser().getId().equals(userId))
            throw new BadRequestException("Not authorized to cancel this order");
        if (order.getStatus() == OrderStatus.SHIPPED || order.getStatus() == OrderStatus.DELIVERED)
            throw new BadRequestException("Cannot cancel order in status: " + order.getStatus());
        // Restore stock
        order.getItems().forEach(item -> item.getProduct().getSizes().stream()
                .filter(s -> s.getSize().equalsIgnoreCase(item.getSize()))
                .findFirst().ifPresent(s -> s.setStock(s.getStock() + item.getQuantity())));
        order.setStatus(OrderStatus.CANCELLED);
        Order saved = orderRepository.save(order);
        trackingRepository.save(OrderTracking.builder()
                .order(saved).status(OrderStatus.CANCELLED)
                .message("Order cancelled by customer").build());
    }

    private OrderDTO mapToDTO(Order o) {
        Address addr = o.getShippingAddress();
        AddressDTO addressDTO = AddressDTO.builder()
                .id(addr.getId()).fullName(addr.getFullName()).phone(addr.getPhone())
                .addressLine1(addr.getAddressLine1()).addressLine2(addr.getAddressLine2())
                .city(addr.getCity()).state(addr.getState()).pincode(addr.getPincode())
                .country(addr.getCountry()).latitude(addr.getLatitude()).longitude(addr.getLongitude())
                .build();

        List<OrderDTO.OrderItemDTO> items = o.getItems().stream().map(i ->
                OrderDTO.OrderItemDTO.builder()
                        .id(i.getId()).productId(i.getProduct().getId())
                        .productName(i.getProductName()).productImage(i.getProductImage())
                        .size(i.getSize()).quantity(i.getQuantity())
                        .price(i.getPrice()).totalPrice(i.getTotalPrice()).build()
        ).collect(Collectors.toList());

        List<OrderDTO.TrackingDTO> tracking = trackingRepository.findByOrderIdOrderByTimestampDesc(o.getId())
                .stream().map(t -> OrderDTO.TrackingDTO.builder()
                        .id(t.getId()).status(t.getStatus()).message(t.getMessage())
                        .location(t.getLocation()).latitude(t.getLatitude()).longitude(t.getLongitude())
                        .timestamp(t.getTimestamp()).build())
                .collect(Collectors.toList());

        return OrderDTO.builder()
                .id(o.getId()).orderNumber(o.getOrderNumber())
                .userId(o.getUser().getId()).userName(o.getUser().getName())
                .userEmail(o.getUser().getEmail()).shippingAddress(addressDTO)
                .subtotal(o.getSubtotal()).discount(o.getDiscount())
                .deliveryCharge(o.getDeliveryCharge()).totalAmount(o.getTotalAmount())
                .status(o.getStatus()).paymentStatus(o.getPaymentStatus())
                .paymentMethod(o.getPaymentMethod()).razorpayOrderId(o.getRazorpayOrderId())
                .deliveryPersonId(o.getDeliveryPerson() != null ? o.getDeliveryPerson().getId() : null)
                .deliveryPersonName(o.getDeliveryPerson() != null ? o.getDeliveryPerson().getName() : null)
                .trackingNumber(o.getTrackingNumber()).estimatedDelivery(o.getEstimatedDelivery())
                .createdAt(o.getCreatedAt()).items(items).trackingHistory(tracking).build();
    }
}