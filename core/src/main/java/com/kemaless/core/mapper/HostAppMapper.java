package com.kemaless.core.mapper;

import com.kemaless.core.dto.request.CreateHostRequest;
import com.kemaless.core.dto.request.UpdateHostRequest;
import com.kemaless.core.dto.response.HostAppResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface HostAppMapper {

    HostAppResponse toResponse(HostApp entity);

    List<HostAppResponse> toResponseList(List<HostApp> entities);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "clientId", ignore = true)
    @Mapping(target = "clientSecretHash", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    HostApp toEntity(CreateHostRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "clientId", ignore = true)
    @Mapping(target = "clientSecretHash", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntityFromRequest(UpdateHostRequest request, @MappingTarget HostApp entity);
}
