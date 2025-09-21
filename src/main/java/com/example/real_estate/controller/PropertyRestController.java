package com.example.real_estate.controller;


import com.example.real_estate.dto.PropertyDto;
import com.example.real_estate.entity.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.example.real_estate.entity.Property;
import com.example.real_estate.entity.PropertyType;
import com.example.real_estate.service.PropertyService;
import com.example.real_estate.service.UserService;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/properties")
@RequiredArgsConstructor
public class PropertyRestController {

    private final PropertyService propertyService;
    private final UserService userService;

    // Public API for browsing properties
    @GetMapping("/public")
    public ResponseEntity<List<Property>> getAllApprovedProperties() {
        return ResponseEntity.ok(propertyService.getAllProperties());
    }

    @GetMapping("/public/{id}")
    public ResponseEntity<Property> getPropertyById(@PathVariable Long id) {
        return ResponseEntity.ok(propertyService.getPropertyById(id));
    }

    @GetMapping("/public/search")
    public ResponseEntity<List<Property>> searchProperties(
            @RequestParam(required = false) String location,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) PropertyType type,
            @RequestParam(required = false) String keyword
    ) {
        return ResponseEntity.ok(propertyService.searchProperties(location, minPrice, maxPrice, type, keyword));
    }


    // Customer/Admin Protected APIs
    @PostMapping
    public ResponseEntity<Property> createProperty(
            @Valid @ModelAttribute PropertyDto propertyDto,
            @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
            @AuthenticationPrincipal UserDetails userDetails) throws IOException {
        User currentUser = userService.findByEmail(userDetails.getUsername());
        propertyDto.setImageFile(imageFile); // Set the MultipartFile to DTO
        Property createdProperty = propertyService.createProperty(propertyDto, currentUser.getId());
        return new ResponseEntity<>(createdProperty, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Property> updateProperty(
            @PathVariable Long id,
            @Valid @ModelAttribute PropertyDto propertyDto,
            @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
            @AuthenticationPrincipal UserDetails userDetails) throws IOException {
        User currentUser = userService.findByEmail(userDetails.getUsername());
        propertyDto.setImageFile(imageFile); // Set the MultipartFile to DTO
        Property updatedProperty = propertyService.updateProperty(id, propertyDto, currentUser.getId());
        return ResponseEntity.ok(updatedProperty);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProperty(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) throws IOException {
        User currentUser = userService.findByEmail(userDetails.getUsername());
        propertyService.deleteProperty(id, currentUser.getId(), currentUser.getRole());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/my-listings")
    public ResponseEntity<List<Property>> getMyListings(@AuthenticationPrincipal UserDetails userDetails) {
        User currentUser = userService.findByEmail(userDetails.getUsername());
        return ResponseEntity.ok(propertyService.getPropertiesByOwner(currentUser.getId()));
    }

    // Admin Specific APIs
    @GetMapping("/admin/pending")
    public ResponseEntity<List<Property>> getAllPendingPropertiesForAdmin() {
        // This method should actually return unapproved properties
        return ResponseEntity.ok(propertyService.getAllPendingProperties());
    }

    @PutMapping("/admin/approve/{id}")
    public ResponseEntity<Property> approveProperty(@PathVariable Long id) {
        Property approvedProperty = propertyService.approveProperty(id);
        return ResponseEntity.ok(approvedProperty);
    }

    @PutMapping("/admin/unapprove/{id}")
    public ResponseEntity<Property> unapproveProperty(@PathVariable Long id) {
        Property unapprovedProperty = propertyService.unapproveProperty(id);
        return ResponseEntity.ok(unapprovedProperty);
    }
}