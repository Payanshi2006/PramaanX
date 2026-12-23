package com.aicte.smartverify.institution.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InstitutionResponse {

    private Long id;
    private String name;
    private String aicteCode;
    private String state;
    private String city;
    private String email;
    private String address;
    private String phone;
    private boolean active;
    private Instant createdAt;
    private Instant updatedAt;
}
