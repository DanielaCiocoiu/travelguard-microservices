package com.travelguard.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;


public class PersonDto {
    @JsonProperty(access = JsonProperty.Access.READ_ONLY) // id-ul îl dă serverul (POST) sau URL-ul (PUT)
    private Integer id;

    // Validarea stă pe DTO (contractul API-ului), ca @Valid din controller să dea 400 înainte de service.
    // Pe vârstă, 0-120 e doar plauzibilitate; limita 18-60 se aplică la emitere (PolicyServiceIml.issue).
    @NotBlank(message = "Name is required")
    @Size(max = 60, message = "Name should have a maximum length of 60 characters")
    private String name;

    @NotNull(message = "Age is required")
    @Min(value = 0, message = "Age must be greater than or equal to 0")
    @Max(value = 120, message = "Age must be less than or equal to 120")
    private Integer age;

    private String nationality;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<Integer> policyIds;

    public PersonDto(Integer id, String name, Integer age, String nationality, List<Integer> policyIds) {
        this.id = id;
        this.name = name;
        this.age = age;
        this.nationality = nationality;
        this.policyIds = policyIds;
    }


    public PersonDto(String name, Integer age, String nationality, List<Integer> policyIds) {
        this.name = name;
        this.age = age;
        this.nationality = nationality;
        this.policyIds = policyIds;
    }

    public PersonDto() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getAge() {
        return age;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public String getNationality() {
        return nationality;
    }

    public void setNationality(String nationality) {
        this.nationality = nationality;
    }

    public List<Integer> getPolicyIds() {
        return policyIds;
    }

    public void setPolicyIds(List<Integer> policyIds) {
        this.policyIds = policyIds;
    }

   }
