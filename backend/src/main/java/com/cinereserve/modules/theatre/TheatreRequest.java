package com.cinereserve.modules.theatre;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TheatreRequest(@NotBlank @Size(max=140) String name, @NotBlank @Size(max=100) String city,
        @NotBlank @Size(max=240) String address, boolean active) {}
