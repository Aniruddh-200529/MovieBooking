package com.cinereserve.modules.show;

import jakarta.validation.constraints.Size;

public record ShowCancellationRequest(@Size(max = 300) String reason) {}
