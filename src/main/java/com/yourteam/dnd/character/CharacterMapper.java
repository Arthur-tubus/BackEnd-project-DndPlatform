package com.yourteam.dnd.character;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface CharacterMapper {

    @Mapping(source = "race.id", target = "raceId")
    @Mapping(source = "race.name", target = "raceName")
    @Mapping(source = "characterClass.id", target = "classId")
    @Mapping(source = "characterClass.name", target = "className")
    CharacterResponse toResponse(DndCharacter character);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "race", ignore = true)
    @Mapping(target = "characterClass", ignore = true)
    @Mapping(target = "ownerId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    DndCharacter toEntity(CharacterRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "race", ignore = true)
    @Mapping(target = "characterClass", ignore = true)
    @Mapping(target = "ownerId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    void update(CharacterRequest request, @MappingTarget DndCharacter character);
}