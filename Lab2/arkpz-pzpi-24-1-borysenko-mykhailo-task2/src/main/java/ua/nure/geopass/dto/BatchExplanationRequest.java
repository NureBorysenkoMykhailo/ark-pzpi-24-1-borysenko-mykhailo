package ua.nure.geopass.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BatchExplanationRequest(@NotBlank @Size(max = 2000) String explanation) { }

