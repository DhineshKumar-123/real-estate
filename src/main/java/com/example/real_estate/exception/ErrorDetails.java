package com.example.real_estate.exception;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ErrorDetails {
    public ErrorDetails(LocalDateTime now, String message2, String string) {
		// TODO Auto-generated constructor stub
	}
	private LocalDateTime timestamp;
    private String message;
    private String details;
}