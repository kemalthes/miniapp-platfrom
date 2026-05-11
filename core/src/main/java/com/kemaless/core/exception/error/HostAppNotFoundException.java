package com.kemaless.core.exception.error;

import java.util.UUID;

public class HostAppNotFoundException extends NotFoundException{
    public HostAppNotFoundException(UUID id) {
        super("Host app with id %s not found".formatted(id));
    }
}
