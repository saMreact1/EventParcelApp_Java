package com.samreact.eventparcel.dto.guest;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BulkImportGuestRequest {

    @NotEmpty(message = "Guests list must not be empty")
    private List<GuestEntry> guests;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class GuestEntry {
        private String fullName;
        private String email;
        private String phone;
    }
}
