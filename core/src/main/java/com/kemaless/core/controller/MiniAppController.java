package com.kemaless.core.controller;

import com.kemaless.core.service.interfaces.MiniAppService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/miniapps")
@RequiredArgsConstructor
public class MiniAppController {

    private final MiniAppService miniAppService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MiniAppDetailedResponse createMiniApp(@Valid @RequestBody CreateMiniAppRequest request) {
        // По умолчанию миниапп создается в статусе DRAFT
        return miniAppService.createMiniApp(request);
    }

    @GetMapping
    public List<MiniAppDetailedResponse> getAllMiniApps() {
        return miniAppService.getAllMiniApps();
    }

    @GetMapping("/{id}")
    public MiniAppDetailedResponse getMiniAppById(@PathVariable UUID id) {
        return miniAppService.getMiniAppById(id);
    }

    @PATCHMapping("/{id}")
    public MiniAppDetailedResponse updateMiniApp(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateMiniAppRequest request
    ) {
        return miniAppService.updateMiniApp(id, request);
    }

    @PostMapping("/{id}/publish")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void publishMiniApp(@PathVariable UUID id) {
        // Меняет статус миниаппа на PUBLISHED, после чего он появляется в каталоге
        miniAppService.publishMiniApp(id);
    }

    @PostMapping("/{id}/stop")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void stopMiniApp(@PathVariable UUID id) {
        // Меняет статус миниаппа на STOPPED (например, для техработ)
        miniAppService.stopMiniApp(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMiniApp(@PathVariable UUID id) {
        miniAppService.deleteMiniApp(id);
    }
}
