package com.kemaless.core.service.interfaces;

import com.kemaless.core.service.auth.DefaultRealmClientCredentials;
import com.kemaless.core.service.auth.GeneratedClientSecret;

import java.util.UUID;

public interface AuthModuleService {

    GeneratedClientSecret generateSecret();

    DefaultRealmClientCredentials createDefaultClient(UUID realmId);

    void disableAllClients(UUID realmId);
}
