package ru.pyatkin.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShareRequestDto {
    @NotNull(message = "expires_in is required")
    @Min(value = 1, message = "expires_in must be at least 1 second")
    private Integer expiresIn;
}
