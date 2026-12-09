package com.travelguard.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.travelguard.model.BenefitAndLimit;
import com.travelguard.model.Person;
import com.travelguard.model.Type;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;


public class PolicyDto {

    private Integer policyId;
    private int eligibility;
    private boolean validity;
    private Type type;
    private BenefitAndLimit benefitAndLimit;
    private double price;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDateTime issueDate;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDateTime lastDayCoveragePeriod;
    @JsonProperty("This policy was created for person with: ")
    private Person createdBy;
    // Clientul trimite id-ul unei persoane existente; polița nu mai creează persoane prin cascade.
    private Integer personId;

    public PolicyDto() {
    }

    public PolicyDto(Integer policyId, int eligibility, boolean validity, Type type,
                     BenefitAndLimit benefitAndLimit, double price, LocalDateTime issueDate, LocalDateTime lastDayCoveragePeriod, Person createdBy, Integer personId) {

        this.policyId = policyId;
        this.eligibility = eligibility;
        this.validity = validity;
        this.type = type;
        this.benefitAndLimit = benefitAndLimit;
        this.price = price;
        this.issueDate = issueDate;
        this.lastDayCoveragePeriod = lastDayCoveragePeriod;
        this.createdBy = createdBy;
        this.personId = personId;
    }

    public PolicyDto(int eligibility, boolean validity, Type type, BenefitAndLimit benefitAndLimit, double price, LocalDateTime issueDate, LocalDateTime lastDayCoveragePeriod, Person createdBy, Integer personId) {
        this.eligibility = eligibility;
        this.validity = validity;
        this.type = type;
        this.benefitAndLimit = benefitAndLimit;
        this.price = price;
        this.issueDate = issueDate;
        this.lastDayCoveragePeriod = lastDayCoveragePeriod;
        this.createdBy = createdBy;
        this.personId = personId;
    }

    public Integer getPolicyId() {
        return policyId;
    }

    public void setPolicyId(Integer policyId) {
        this.policyId = policyId;
    }

    public int getEligibility() {
        return eligibility;
    }

    public void setEligibility(int eligibility) {
        this.eligibility = eligibility;
    }

    public boolean isValidity() {
        return validity;
    }

    public void setValidity(boolean validity) {
        this.validity = validity;
    }

    public Type getType() {
        return type;
    }

    public void setType(Type type) {
        this.type = type;
    }

    public BenefitAndLimit getBenefitAndLimit() {
        return benefitAndLimit;
    }

    public void setBenefitAndLimit(BenefitAndLimit benefitAndLimit) {
        this.benefitAndLimit = benefitAndLimit;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public LocalDateTime getIssueDate() {
        return issueDate;
    }

    public void setIssueDate(LocalDateTime issueDate) {
        this.issueDate = issueDate;
    }

    public LocalDateTime getLastDayCoveragePeriod() {
        return lastDayCoveragePeriod;
    }

    public void setLastDayCoveragePeriod(LocalDateTime lastDayCoveragePeriod) {
        this.lastDayCoveragePeriod = lastDayCoveragePeriod;
    }

    public Person getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(Person createdBy) {
        this.createdBy = createdBy;
    }

    public Integer getPersonId() {
        return personId;
    }

    public void setPersonId(Integer personId) {
        this.personId = personId;
    }

}
