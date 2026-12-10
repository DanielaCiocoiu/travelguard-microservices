package com.travelguard.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Builder;

import java.time.LocalDateTime;

@Entity
@Builder(toBuilder = true)
@Table(name = "policies")
public class Policy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", unique = true)
    private Integer id;

    @Column(name = "eligibility")
    private int eligibility;

    @Column(name = "validity")
    private boolean validity;

    @Enumerated(EnumType.STRING)
    @Column(name = "type")
    private Type type;

    @Enumerated(EnumType.STRING)
    @Column(name = "benefit_and_limit")
    private BenefitAndLimit benefitAndLimit;

    @Positive
    @Column(name = "price")
    private double price;

    @Column(name = "issue_date")
    @NotNull
    private LocalDateTime issueDate;

    @Column(name = "last_day_coverage_period")
    @NotNull
    private LocalDateTime lastDayCoveragePeriod;

    // Partea care deține FK-ul policies.person_id. Fără cascade: ștergerea unei polițe
    // nu are voie să atingă clientul. optional = false se potrivește cu NOT NULL din V3.
    // LAZY: @ManyToOne e EAGER implicit în JPA, iar findAll() făcea 1 + 11 query-uri (unul per proprietar).
    // Cine are nevoie de proprietar îl cere explicit (@EntityGraph / JOIN FETCH); id-ul vine din proxy fără query.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "person_id", nullable = false)
    @JsonIgnore
    private Person createdBy;

    public Policy(int eligibility, boolean validity, Type type, BenefitAndLimit benefitAndLimit, double price, LocalDateTime issueDate, LocalDateTime lastDayCoveragePeriod, Person createdBy) {
        this.eligibility = eligibility;
        this.validity = validity;
        this.type = type;
        this.benefitAndLimit = benefitAndLimit;
        this.price = price;
        this.issueDate = issueDate;
        this.lastDayCoveragePeriod = lastDayCoveragePeriod;
        this.createdBy = createdBy;
    }

    public Policy(Integer id, int eligibility, boolean validity, Type type, BenefitAndLimit benefitAndLimit, double price, LocalDateTime issueDate, LocalDateTime lastDayCoveragePeriod, Person createdBy) {
        this.id = id;
        this.eligibility = eligibility;
        this.validity = validity;
        this.type = type;
        this.benefitAndLimit = benefitAndLimit;
        this.price = price;
        this.issueDate = issueDate;
        this.lastDayCoveragePeriod = lastDayCoveragePeriod;
        this.createdBy = createdBy;
    }
    public Person getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(Person createdBy) {
        this.createdBy = createdBy;
    }

    public Policy() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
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

    // equals pe id: două entități noi (id null) nu sunt egale; instanceof acceptă proxy-urile Hibernate.
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Policy other)) return false;
        return id != null && id.equals(other.getId());
    }

    // constant: nu se schimbă când persist() generează id-ul
    @Override
    public int hashCode() {
        return Policy.class.hashCode();
    }

    // fără relații: fără recursivitate și fără lazy loading ascuns în loguri
    @Override
    public String toString() {
        return "Policy{id=" + id + ", type=" + type + ", benefitAndLimit=" + benefitAndLimit
                + ", price=" + price + ", validity=" + validity + ", issueDate=" + issueDate
                + ", lastDayCoveragePeriod=" + lastDayCoveragePeriod + '}';
    }
}
