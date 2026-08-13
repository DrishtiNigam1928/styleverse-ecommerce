package com.ecommerce.controller;

import com.ecommerce.dto.AddressDTO;
import com.ecommerce.dto.ApiResponse;
import com.ecommerce.entity.Address;
import com.ecommerce.entity.User;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class UserController {

    private final UserRepository userRepository;

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }

    // GET all addresses
    @GetMapping("/{userId}/addresses")
    public ResponseEntity<ApiResponse<List<AddressDTO>>> getAddresses(@PathVariable Long userId) {
        User user = getUser(userId);
        List<AddressDTO> addresses = user.getAddresses().stream()
                .map(this::mapAddress).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success(addresses));
    }

    // POST add new address
    @PostMapping("/{userId}/addresses")
    public ResponseEntity<ApiResponse<AddressDTO>> addAddress(
            @PathVariable Long userId,
            @RequestBody AddressDTO request) {
        User user = getUser(userId);

        Address address = Address.builder()
                .fullName(request.getFullName())
                .phone(request.getPhone())
                .addressLine1(request.getAddressLine1())
                .addressLine2(request.getAddressLine2())
                .city(request.getCity())
                .state(request.getState())
                .pincode(request.getPincode())
                .country(request.getCountry() != null ? request.getCountry() : "India")
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .isDefault(user.getAddresses().isEmpty())
                .user(user)
                .build();

        user.getAddresses().add(address);
        userRepository.save(user);

        // Return the saved address
        List<Address> saved = user.getAddresses();
        Address lastSaved = saved.get(saved.size() - 1);
        return ResponseEntity.ok(ApiResponse.success(mapAddress(lastSaved), "Address saved!"));
    }

    // PUT update address
    @PutMapping("/{userId}/addresses/{addressId}")
    public ResponseEntity<ApiResponse<AddressDTO>> updateAddress(
            @PathVariable Long userId,
            @PathVariable Long addressId,
            @RequestBody AddressDTO request) {
        User user = getUser(userId);
        Address address = user.getAddresses().stream()
                .filter(a -> a.getId().equals(addressId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));

        address.setFullName(request.getFullName());
        address.setPhone(request.getPhone());
        address.setAddressLine1(request.getAddressLine1());
        address.setAddressLine2(request.getAddressLine2());
        address.setCity(request.getCity());
        address.setState(request.getState());
        address.setPincode(request.getPincode());
        address.setCountry(request.getCountry() != null ? request.getCountry() : "India");
        userRepository.save(user);
        return ResponseEntity.ok(ApiResponse.success(mapAddress(address), "Address updated!"));
    }

    // DELETE address
    @DeleteMapping("/{userId}/addresses/{addressId}")
    public ResponseEntity<ApiResponse<Void>> deleteAddress(
            @PathVariable Long userId,
            @PathVariable Long addressId) {
        User user = getUser(userId);
        user.getAddresses().removeIf(a -> a.getId().equals(addressId));
        userRepository.save(user);
        return ResponseEntity.ok(ApiResponse.success(null, "Address removed"));
    }

    private AddressDTO mapAddress(Address a) {
        return AddressDTO.builder()
                .id(a.getId())
                .fullName(a.getFullName())
                .phone(a.getPhone())
                .addressLine1(a.getAddressLine1())
                .addressLine2(a.getAddressLine2())
                .city(a.getCity())
                .state(a.getState())
                .pincode(a.getPincode())
                .country(a.getCountry())
                .latitude(a.getLatitude())
                .longitude(a.getLongitude())
                .isDefault(a.isDefault())
                .build();
    }
}
