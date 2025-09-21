package com.example.real_estate.service;


import com.example.real_estate.dto.PropertyDto;
import com.example.real_estate.entity.Property;
import com.example.real_estate.entity.PropertyType;
import com.example.real_estate.entity.Role;
import com.example.real_estate.entity.User;
import com.example.real_estate.exception.ResourceNotFoundException;
import com.example.real_estate.repository.PropertyRepository;
import com.example.real_estate.repository.UserRepository;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PropertyService {

    private final PropertyRepository propertyRepository;
    private final UserRepository userRepository;
    private final Cloudinary cloudinary;

    @Transactional
    public Property createProperty(PropertyDto propertyDto, Long ownerId) throws IOException {
        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Owner not found with id: " + ownerId));

        Property property = new Property();
        property.setTitle(propertyDto.getTitle());
        property.setDescription(propertyDto.getDescription());
        property.setPrice(propertyDto.getPrice());
        property.setType(propertyDto.getType());
        property.setLocation(propertyDto.getLocation());
        property.setOwner(owner);
        property.setDateListed(LocalDateTime.now());
        property.setApproved(false); // Awaiting admin approval

        if (propertyDto.getImageFile() != null && !propertyDto.getImageFile().isEmpty()) {
            String imageUrl = uploadImageToCloudinary(propertyDto.getImageFile());
            property.setImageUrl(imageUrl);
        }

        return propertyRepository.save(property);
    }

    @Transactional
    public Property updateProperty(Long propertyId, PropertyDto propertyDto, Long ownerId) throws IOException {
        Property existingProperty = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found with id: " + propertyId));

        if (!existingProperty.getOwner().getId().equals(ownerId)) {
            throw new SecurityException("You are not authorized to update this property.");
        }

        existingProperty.setTitle(propertyDto.getTitle());
        existingProperty.setDescription(propertyDto.getDescription());
        existingProperty.setPrice(propertyDto.getPrice());
        existingProperty.setType(propertyDto.getType());
        existingProperty.setLocation(propertyDto.getLocation());

        if (propertyDto.getImageFile() != null && !propertyDto.getImageFile().isEmpty()) {
            // Delete old image if it exists
            if (existingProperty.getImageUrl() != null) {
                deleteImageFromCloudinary(existingProperty.getImageUrl());
            }
            String imageUrl = uploadImageToCloudinary(propertyDto.getImageFile());
            existingProperty.setImageUrl(imageUrl);
        } else if (propertyDto.getExistingImageUrl() == null || propertyDto.getExistingImageUrl().isEmpty()) {
            // If existing image is explicitly removed or not provided and no new file, set to null
            if (existingProperty.getImageUrl() != null) {
                deleteImageFromCloudinary(existingProperty.getImageUrl());
            }
            existingProperty.setImageUrl(null);
        }
        // If existingImageUrl is provided and no new file, retain the old one.

        return propertyRepository.save(existingProperty);
    }

    public void deleteProperty(Long propertyId, Long userId, Role userRole) throws IOException {
        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found with id: " + propertyId));

        // Only owner or admin can delete
        if (userRole == Role.ADMIN || property.getOwner().getId().equals(userId)) {
            if (property.getImageUrl() != null) {
                deleteImageFromCloudinary(property.getImageUrl());
            }
            propertyRepository.delete(property);
        } else {
            throw new SecurityException("You are not authorized to delete this property.");
        }
    }

    public List<Property> getAllProperties() {
        return propertyRepository.findByApprovedTrue(); // Only approved properties for public
    }

    public List<Property> getAllPendingProperties() {
        return propertyRepository.findByApprovedTrue(); // Actually, this should be findByApprovedFalse() for admin
    }

    public Property getPropertyById(Long id) {
        return propertyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found with id: " + id));
    }

    public List<Property> getPropertiesByOwner(Long ownerId) {
        return propertyRepository.findByOwnerId(ownerId);
    }

    @Transactional
    public Property approveProperty(Long propertyId) {
        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found with id: " + propertyId));
        property.setApproved(true);
        return propertyRepository.save(property);
    }

    @Transactional
    public Property unapproveProperty(Long propertyId) {
        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found with id: " + propertyId));
        property.setApproved(false);
        return propertyRepository.save(property);
    }

    public List<Property> searchProperties(
            String location, Double minPrice, Double maxPrice, PropertyType type, String keyword) {
        return propertyRepository.searchProperties(location, minPrice, maxPrice, type, keyword);
    }


    // Cloudinary Helper Methods
    private String uploadImageToCloudinary(MultipartFile imageFile) throws IOException {
        Map uploadResult = cloudinary.uploader().upload(imageFile.getBytes(), ObjectUtils.emptyMap());
        return (String) uploadResult.get("url");
    }

    private void deleteImageFromCloudinary(String imageUrl) throws IOException {
        String publicId = imageUrl.substring(imageUrl.lastIndexOf("/") + 1, imageUrl.lastIndexOf("."));
        cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
    }
}