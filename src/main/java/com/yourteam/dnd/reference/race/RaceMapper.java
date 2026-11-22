package com.yourteam.dnd.reference.race;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface RaceMapper {

    RaceResponse toResponse(Race race);

    @Mapping(target = "id", ignore = true)
    Race toEntity(RaceRequest request);

    @Mapping(target = "id", ignore = true)
    void update(RaceRequest request, @MappingTarget Race race);
}