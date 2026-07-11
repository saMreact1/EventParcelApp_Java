package com.samreact.eventparcel.dto.group;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateGroupRequest {
    @NotBlank(message = "Group name is required")
    @Size(max = 200)
    private String name;

    @Size(max = 2000)
    private String description;

    @Pattern(regexp = "^(NGN|USD|GBP|EUR|GHS|KES|ZAR)?$", message = "Currency must be a valid currency code")
    private String currency;

    @NotBlank(message = "Privacy is required")
    private String privacy;
}
