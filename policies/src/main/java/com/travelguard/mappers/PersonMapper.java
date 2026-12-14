package com.travelguard.mappers;

import com.travelguard.dto.PersonDto;
import com.travelguard.model.Person;
import com.travelguard.model.Policy;
import org.mapstruct.InheritInverseConfiguration;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PersonMapper {

    @Mapping(target = "policyIds", source = "policyList")
    PersonDto toDto(Person person);

    @InheritInverseConfiguration
    @Mapping(target = "policyList", ignore = true)
    Person toEntity(PersonDto personDto);

    List<PersonDto> toDtoList(List<Person> personList);

    default Integer toPolicyId(Policy policy) {
        return policy.getId();
    }
}
