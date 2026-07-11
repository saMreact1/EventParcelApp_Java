package com.samreact.eventparcel.dto.guest;

import com.samreact.eventparcel.domain.enums.RsvpStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateGuestRequest {

    @Size(max = 150, message = "Name must not exceed 150 characters")
    private String fullName;

    @Email(message = "Invalid email format")
    private String email;

    @Size(max = 20, message = "Phone must not exceed 20 characters")
    private String phone;

    private Boolean invitationSent;

    private RsvpStatus rsvpStatus;
}
