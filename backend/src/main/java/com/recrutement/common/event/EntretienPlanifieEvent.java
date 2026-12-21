package com.recrutement.common.event;

import java.util.UUID;

public record EntretienPlanifieEvent(UUID entretienId, boolean modification) {
}