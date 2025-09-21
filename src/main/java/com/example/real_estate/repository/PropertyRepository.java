package com.example.real_estate.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.real_estate.entity.Property;
import com.example.real_estate.entity.PropertyType;

public interface PropertyRepository extends JpaRepository<Property, Long> {
    List<Property> findByOwnerId(Long ownerId);
    List<Property> findByApprovedTrue(); // For public viewing

    @Query("SELECT p FROM Property p WHERE p.approved = true AND " +
           "(:location IS NULL OR p.location LIKE %:location%) AND " +
           "(:minPrice IS NULL OR p.price >= :minPrice) AND " +
           "(:maxPrice IS NULL OR p.price <= :maxPrice) AND " +
           "(:type IS NULL OR p.type = :type) AND " +
           "(:keyword IS NULL OR p.title LIKE %:keyword% OR p.description LIKE %:keyword%)")
    List<Property> searchProperties(
            @Param("location") String location,
            @Param("minPrice") Double minPrice,
            @Param("maxPrice") Double maxPrice,
            @Param("type") PropertyType type,
            @Param("keyword") String keyword
    );
}
