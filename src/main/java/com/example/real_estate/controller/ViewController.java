package com.example.real_estate.controller;


import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.real_estate.dto.PropertyDto;
import com.example.real_estate.dto.UserLoginDto;
import com.example.real_estate.dto.UserRegistrationDto;
import com.example.real_estate.entity.Property;
import com.example.real_estate.entity.PropertyType;
import com.example.real_estate.entity.User;
import com.example.real_estate.entity.Role;
import com.example.real_estate.service.PropertyService;
import com.example.real_estate.service.UserService;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequiredArgsConstructor
public class ViewController {

    private final UserService userService;
    private final PropertyService propertyService;

    // --- Public Views ---
    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("properties", propertyService.getAllProperties());
        model.addAttribute("propertyTypes", PropertyType.values());
        model.addAttribute("searchPropertyDto", new PropertyDto()); // For search form
        return "index";
    }

    @GetMapping("/properties/{id}")
    public String viewProperty(@PathVariable Long id, Model model) {
        Property property = propertyService.getPropertyById(id);
        model.addAttribute("property", property);
        return "property-detail";
    }

    @GetMapping("/properties/search")
    public String searchProperties(
            @RequestParam(value = "location", required = false) String location,
            @RequestParam(value = "minPrice", required = false) Double minPrice,
            @RequestParam(value = "maxPrice", required = false) Double maxPrice,
            @RequestParam(value = "type", required = false) PropertyType type,
            @RequestParam(value = "keyword", required = false) String keyword,
            Model model) {
        List<Property> searchResults = propertyService.searchProperties(location, minPrice, maxPrice, type, keyword);
        model.addAttribute("properties", searchResults);
        model.addAttribute("propertyTypes", PropertyType.values());
        model.addAttribute("searchPropertyDto", new PropertyDto()); // For search form
        // Retain search parameters for display or re-submission
        model.addAttribute("location", location);
        model.addAttribute("minPrice", minPrice);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("type", type);
        model.addAttribute("keyword", keyword);
        return "index"; // Or a dedicated search results page
    }


    // --- Authentication Views ---
    @GetMapping("/login")
    public String login(Model model, @RequestParam(value = "error", required = false) String error) {
        model.addAttribute("userLoginDto", new UserLoginDto());
        if (error != null) {
            model.addAttribute("errorMessage", "Invalid username or password.");
        }
        return "login";
    }

    @PostMapping("/login")
    public String performLogin(@ModelAttribute("userLoginDto") UserLoginDto loginDto, RedirectAttributes redirectAttributes) {
        // In a Thymeleaf application with Spring Security Form Login,
        // Spring Security usually handles the POST /login endpoint.
        // If login fails, it redirects back to /login?error.
        // If successful, it redirects to the default success URL (e.g., /dashboard).
        // This method primarily exists to show the form.
        // If you were handling login programmatically here (e.g., for JWT token),
        // you'd call userService.loginUser(loginDto) and then manage redirects/session.
        // For standard Spring Security form login, this POST mapping is often not explicitly needed
        // unless you have custom logic *before* Spring Security processes it.
        return "redirect:/dashboard"; // Default redirect after successful login
    }

    @GetMapping("/register")
    public String register(Model model) {
        model.addAttribute("userRegistrationDto", new UserRegistrationDto());
        return "register";
    }

    @PostMapping("/register")
    public String registerUser(@Valid @ModelAttribute("userRegistrationDto") UserRegistrationDto registrationDto,
                               BindingResult result,
                               RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return "register";
        }
        try {
            userService.registerUser(registrationDto);
            redirectAttributes.addFlashAttribute("successMessage", "Registration successful! Please login.");
            return "redirect:/login";
        } catch (Exception e) { // Catch UserAlreadyExistsException or other service errors
            result.rejectValue("email", "error.user", e.getMessage());
            return "register";
        }
    }

    @GetMapping("/logout")
    public String logout(HttpServletRequest request, HttpServletResponse response) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            new SecurityContextLogoutHandler().logout(request, response, auth);
        }
        return "redirect:/login?logout";
    }

    // --- Customer Views ---
    @GetMapping("/dashboard")
    public String customerDashboard(Model model, Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated() && authentication.getPrincipal() instanceof UserDetails) {
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            User currentUser = userService.findByEmail(userDetails.getUsername());
            if (currentUser.getRole() == Role.CUSTOMER) {
                List<Property> userProperties = propertyService.getPropertiesByOwner(currentUser.getId());
                model.addAttribute("properties", userProperties);
                return "customer/dashboard";
            } else if (currentUser.getRole() == Role.ADMIN) {
                return "redirect:/admin/dashboard";
            }
        }
        return "redirect:/login";
    }

    @GetMapping("/properties/new")
    public String createPropertyForm(Model model) {
        model.addAttribute("propertyDto", new PropertyDto());
        model.addAttribute("propertyTypes", PropertyType.values());
        return "customer/property-form";
    }

    @PostMapping("/properties/new")
    public String createProperty(@Valid @ModelAttribute("propertyDto") PropertyDto propertyDto,
                                 BindingResult result,
                                 @RequestParam("imageFile") MultipartFile imageFile,
                                 Authentication authentication,
                                 RedirectAttributes redirectAttributes,
                                 Model model) {
        if (result.hasErrors()) {
            model.addAttribute("propertyTypes", PropertyType.values());
            return "customer/property-form";
        }
        try {
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            User currentUser = userService.findByEmail(userDetails.getUsername());
            propertyDto.setImageFile(imageFile);
            propertyService.createProperty(propertyDto, currentUser.getId());
            redirectAttributes.addFlashAttribute("successMessage", "Property listed successfully! Awaiting admin approval.");
            return "redirect:/dashboard";
        } catch (IOException e) {
            result.reject("imageError", "Failed to upload image: " + e.getMessage());
            model.addAttribute("propertyTypes", PropertyType.values());
            return "customer/property-form";
        } catch (Exception e) {
            result.reject("globalError", "Error creating property: " + e.getMessage());
            model.addAttribute("propertyTypes", PropertyType.values());
            return "customer/property-form";
        }
    }

    @GetMapping("/properties/edit/{id}")
    public String editPropertyForm(@PathVariable Long id, Model model, Authentication authentication) {
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        User currentUser = userService.findByEmail(userDetails.getUsername());

        Property property = propertyService.getPropertyById(id);
        if (!property.getOwner().getId().equals(currentUser.getId())) {
            // Not authorized to edit this property
            return "redirect:/dashboard"; // Or show an access denied page
        }

        PropertyDto propertyDto = new PropertyDto();
        propertyDto.setId(property.getId());
        propertyDto.setTitle(property.getTitle());
        propertyDto.setDescription(property.getDescription());
        propertyDto.setPrice(property.getPrice());
        propertyDto.setType(property.getType());
        propertyDto.setLocation(property.getLocation());
        propertyDto.setExistingImageUrl(property.getImageUrl()); // Pass existing image URL

        model.addAttribute("propertyDto", propertyDto);
        model.addAttribute("propertyTypes", PropertyType.values());
        return "customer/property-form";
    }

    @PostMapping("/properties/edit/{id}")
    public String updateProperty(@PathVariable Long id,
                                 @Valid @ModelAttribute("propertyDto") PropertyDto propertyDto,
                                 BindingResult result,
                                 @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                                 Authentication authentication,
                                 RedirectAttributes redirectAttributes,
                                 Model model) {
        if (result.hasErrors()) {
            model.addAttribute("propertyTypes", PropertyType.values());
            return "customer/property-form";
        }
        try {
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            User currentUser = userService.findByEmail(userDetails.getUsername());
            propertyDto.setImageFile(imageFile);
            propertyService.updateProperty(id, propertyDto, currentUser.getId());
            redirectAttributes.addFlashAttribute("successMessage", "Property updated successfully!");
            return "redirect:/dashboard";
        } catch (IOException e) {
            result.reject("imageError", "Failed to upload image: " + e.getMessage());
            model.addAttribute("propertyTypes", PropertyType.values());
            return "customer/property-form";
        } catch (Exception e) {
            result.reject("globalError", "Error updating property: " + e.getMessage());
            model.addAttribute("propertyTypes", PropertyType.values());
            return "customer/property-form";
        }
    }

    @PostMapping("/properties/delete/{id}")
    public String deleteProperty(@PathVariable Long id, Authentication authentication, RedirectAttributes redirectAttributes) {
        try {
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            User currentUser = userService.findByEmail(userDetails.getUsername());
            propertyService.deleteProperty(id, currentUser.getId(), currentUser.getRole());
            redirectAttributes.addFlashAttribute("successMessage", "Property deleted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error deleting property: " + e.getMessage());
        }
        return "redirect:/dashboard";
    }

    // --- Admin Views ---
    @GetMapping("/admin/dashboard")
    public String adminDashboard(Model model) {
        model.addAttribute("allUsers", userService.getAllUsers());
        model.addAttribute("pendingProperties", propertyService.getAllPendingProperties()); // Should be unapproved
        model.addAttribute("allProperties", propertyService.getAllProperties()); // All approved properties
        return "admin/dashboard";
    }

    @GetMapping("/admin/users/{id}/edit")
    public String adminEditUserForm(@PathVariable Long id, Model model) {
        User user = userService.getUserById(id);
        UserRegistrationDto userDto = new UserRegistrationDto();
        userDto.setName(user.getName());
        userDto.setEmail(user.getEmail());
        userDto.setRole(user.getRole());
        model.addAttribute("userDto", userDto);
        model.addAttribute("userId", id);
        return "admin/user-form";
    }

    @PostMapping("/admin/users/{id}/edit")
    public String adminUpdateUser(@PathVariable Long id,
                                  @Valid @ModelAttribute("userDto") UserRegistrationDto userDto,
                                  BindingResult result,
                                  RedirectAttributes redirectAttributes,
                                  Model model) {
        if (result.hasErrors()) {
            model.addAttribute("userId", id);
            return "admin/user-form";
        }
        try {
            userService.updateUser(id, userDto);
            redirectAttributes.addFlashAttribute("successMessage", "User updated successfully!");
            return "redirect:/admin/dashboard";
        } catch (Exception e) {
            result.reject("globalError", "Error updating user: " + e.getMessage());
            model.addAttribute("userId", id);
            return "admin/user-form";
        }
    }

    @PostMapping("/admin/users/{id}/delete")
    public String adminDeleteUser(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            userService.deleteUser(id);
            redirectAttributes.addFlashAttribute("successMessage", "User deleted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error deleting user: " + e.getMessage());
        }
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/admin/properties/{id}/approve")
    public String adminApproveProperty(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            propertyService.approveProperty(id);
            redirectAttributes.addFlashAttribute("successMessage", "Property approved successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error approving property: " + e.getMessage());
        }
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/admin/properties/{id}/delete")
    public String adminDeleteProperty(@PathVariable Long id, Authentication authentication, RedirectAttributes redirectAttributes) {
        try {
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            User currentUser = userService.findByEmail(userDetails.getUsername());
            propertyService.deleteProperty(id, currentUser.getId(), currentUser.getRole());
            redirectAttributes.addFlashAttribute("successMessage", "Property deleted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error deleting property: " + e.getMessage());
        }
        return "redirect:/admin/dashboard";
    }
}
