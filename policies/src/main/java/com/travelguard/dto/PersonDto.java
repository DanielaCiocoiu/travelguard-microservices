package com.travelguard.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.travelguard.model.Policy;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;


public class PersonDto {

    private Integer id;
    // Validarea stă pe DTO (contractul API-ului), ca @Valid din controller să dea 400 înainte de service.
    // Aceleași limite rămân pe entitate, ca plasă de siguranță la persist.
    @NotBlank(message = "Name is required")
    @Size(max = 60, message = "Name should have a maximum length of 60 characters")
    private String name;
    @NotNull(message = "Age is required")
    @Min(value = 18, message = "Age must be greater than or equal to 18")
    @Max(value = 60, message = "Age must be less than or equal to 60")
    private Integer age;
    private String nationality;
    @JsonSerialize
    @JsonProperty("Policies list for each person: ")
    private List<Policy> policyList;

    public PersonDto(Integer id, String name, Integer age, String nationality, List<Policy> policyList) {
        this.id = id;
        this.name = name;
        this.age = age;
        this.nationality = nationality;
        this.policyList = policyList;
    }


    public PersonDto(String name, Integer age, String nationality, List<Policy> policyList) {
        this.name = name;
        this.age = age;
        this.nationality = nationality;
        this.policyList = policyList;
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

    public List<Policy> getPolicyList() {
        return policyList;
    }

    public void setPolicyList(List<Policy> policyList) {
        this.policyList = policyList;
    }

   }
