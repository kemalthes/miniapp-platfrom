package com.kemaless.core.service.interfaces;

import com.kemaless.core.dto.request.CreateMiniAppRequest;
import com.kemaless.core.dto.request.UpdateMiniAppRequest;
import com.kemaless.core.dto.response.MiniAppResponse;

import java.util.List;
import java.util.UUID;

public interface MiniAppService {

    MiniAppResponse createMiniApp(CreateMiniAppRequest request);

    List<MiniAppResponse> getAllMiniApps();

    MiniAppResponse getMiniAppById(UUID id);

    MiniAppResponse updateMiniApp(UUID id, UpdateMiniAppRequest request);

    void publishMiniApp(UUID id);

    void stopMiniApp(UUID id);

    void deleteMiniApp(UUID id);
}
