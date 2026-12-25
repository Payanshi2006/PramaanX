package com.aicte.smartverify.institution.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InstitutionRequest {

    @NotBlank(message = "Institution name is required")
    @Size(max = 180, message = "Institution name must not exceed 180 characters")
    private String name;

    @NotBlank(message = "AICTE code is required")
    @Size(max = 50, message = "AICTE code must not exceed 50 characters")
    private String aicteCode;

    @NotBlank(message = "State is required")
    @Size(max = 80, message = "State must not exceed 80 characters")
    private String state;

    @NotBlank(message = "City is required")
    @Size(max = 80, message = "City must not exceed 80 characters")
    private String city;

    @NotBlank(message = "Institution email is required")
    @Email(message = "Enter a valid email address")
    @Size(max = 180, message = "Email must not exceed 180 characters")
    private String email;

    @Size(max = 500, message = "Address must not exceed 500 characters")
    private String address;

    @Size(max = 30, message = "Phone must not exceed 30 characters")
    private String phone;
}
