package com.example.real_estate.dto;



import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

import com.example.real_estate.entity.PropertyType;

@Data
public class PropertyDto {
    private Long id; // For editing
    @NotBlank(message = "Title cannot be empty")
    private String title;

    @NotBlank(message = "Description cannot be empty")
    private String description;

    @NotNull(message = "Price cannot be empty")
    @Positive(message = "Price must be positive")
    private Double price;

    @NotNull(message = "Property type cannot be empty")
    private PropertyType type;

    @NotBlank(message = "Location cannot be empty")
    private String location;

    private MultipartFile imageFile; // For new image uploads
    private String existingImageUrl; // To retain image if not updated

    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public Double getPrice() { return price; }
    public PropertyType getType() { return type; }
    public String getLocation() { return location; }
    public org.springframework.web.multipart.MultipartFile getImageFile() { return imageFile; }
    public String getExistingImageUrl() { return existingImageUrl; }
}