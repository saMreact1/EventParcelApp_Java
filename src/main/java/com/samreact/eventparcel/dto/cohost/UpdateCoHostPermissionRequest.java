package com.samreact.eventparcel.dto.cohost;

import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateCoHostPermissionRequest {

    @Pattern(regexp = "VIEW|EDIT", message = "Permission must be either VIEW or EDIT")
    private String permission;
}
