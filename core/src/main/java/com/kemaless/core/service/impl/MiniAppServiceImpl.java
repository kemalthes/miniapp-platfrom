package com.kemaless.core.service.impl;

import com.kemaless.core.dto.request.CreateMiniAppRequest;
import com.kemaless.core.dto.request.UpdateMiniAppRequest;
import com.kemaless.core.dto.response.MiniAppResponse;
import com.kemaless.core.enums.AppStatus;
import com.kemaless.core.exception.error.NotFoundException;
import com.kemaless.core.mapper.MiniAppMapper;
import com.kemaless.core.model.MiniApp;
import com.kemaless.core.repository.MiniAppRepository;
import com.kemaless.core.service.interfaces.MiniAppService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MiniAppServiceImpl implements MiniAppService {

    private final MiniAppRepository miniAppRepository;
    private final MiniAppMapper miniAppMapper;

    @Override
    @Transactional
    public MiniAppResponse createMiniApp(CreateMiniAppRequest request) {
        if (miniAppRepository.existsByCode(request.code())) {
            throw new IllegalStateException("Миниапп с кодом «" + request.code() + "» уже существует");
        }
        MiniApp entity = miniAppMapper.toEntity(request);
        entity.setStatus(AppStatus.DRAFT);
        MiniApp saved = miniAppRepository.save(entity);
        return miniAppMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MiniAppResponse> getAllMiniApps() {
        return miniAppRepository.findAll().stream()
                .map(miniAppMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MiniAppResponse getMiniAppById(UUID id) {
        return miniAppMapper.toResponse(load(id));
    }

    @Override
    @Transactional
    public MiniAppResponse updateMiniApp(UUID id, UpdateMiniAppRequest request) {
        MiniApp entity = load(id);
        miniAppMapper.updateEntityFromRequest(request, entity);
        return miniAppMapper.toResponse(miniAppRepository.save(entity));
    }

    @Override
    @Transactional
    public void publishMiniApp(UUID id) {
        MiniApp entity = load(id);
        entity.setStatus(AppStatus.PUBLISHED);
        miniAppRepository.save(entity);
    }

    @Override
    @Transactional
    public void stopMiniApp(UUID id) {
        MiniApp entity = load(id);
        entity.setStatus(AppStatus.DEPRECATED);
        miniAppRepository.save(entity);
    }

    @Override
    @Transactional
    public void deleteMiniApp(UUID id) {
        miniAppRepository.delete(load(id));
    }

    private MiniApp load(UUID id) {
        return miniAppRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Миниапп не найден: " + id));
    }
}
