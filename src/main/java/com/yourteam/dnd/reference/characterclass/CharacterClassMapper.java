package com.yourteam.dnd.reference.characterclass;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface CharacterClassMapper {

    CharacterClassResponse toResponse(CharacterClass characterclass);

    @Mapping(target = "id", ignore = true)
    CharacterClass toEntity(CharacterClassRequest request);

    @Mapping(target = "id", ignore = true)
    void update(CharacterClassRequest request, @MappingTarget CharacterClass characterclass);
}