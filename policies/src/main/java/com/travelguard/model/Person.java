package com.travelguard.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Builder;
import org.hibernate.annotations.BatchSize;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "persons")
public class Person {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", unique = true)
    private Integer id;

    @Size(max = 60, message = "Name should have a maximum length of 60 characters")
    @Column(name = "name")
    private String name;

    // Legătura cont <-> dosar: se setează doar prin linkAccount (PUT /person/{id}/account),
    // nu la creare și nu prin PersonDto, ca dreptul de a edita numele să nu mute dosarul pe alt cont.
    @Column(name = "username")
    private String userName;

    @Column(name = "linked_by")
    private String linkedBy;

    @Column(name = "linked_at")
    private LocalDateTime linkedAt;

    @Min(value = 18, message = "Age must be greater than or equal to 18")
    @Max(value = 60, message = "Age must be less than or equal to 60")
    @Column(name = "age")
    private Integer age;

    @Column(name = "nationality")
    private String nationality;

    // Partea inversă a relației: FK-ul (policies.person_id) e deținut de Policy.createdBy.
    // Fără cascade și fără orphanRemoval: polițele sunt înregistrări de business (audit),
    // nu se șterg niciodată ca efect secundar. Ștergerea unei persoane cu polițe e blocată de FK.
    // LAZY (implicit pentru @OneToMany): findAll() făcea 1 + 21 query-uri. PersonRepository le aduce
    // cu @EntityGraph acolo unde PersonDto chiar le afișează.
    // @JsonIgnore: endpoint-urile care întorc direct entitatea nu ating colecția în afara tranzacției
    // (open-in-view=false), deci nici LazyInitializationException.
    // @BatchSize: pe liste paginate, polițele tuturor persoanelor din pagină vin într-un singur
    // SELECT ... WHERE person_id IN (...), nu câte unul pe persoană (N+1). Fetch join nu se poate:
    // JOIN pe colecție + paginare = paginare în memorie.
    @OneToMany(mappedBy = "createdBy")
    @BatchSize(size = 50)
    @JsonIgnore
    private List<Policy> policyList;

    // @Builder pe constructor, nu pe clasă: pe clasă, Lombok ar cere un constructor cu TOATE câmpurile,
    // deci și cu cele de legătură. Așa builder-ul nu poate crea o persoană deja legată de un cont.
    @Builder(toBuilder = true)
    public Person(Integer id, String name, Integer age, String nationality, List<Policy> policyList) {
        this.id = id;
        this.name = name;
        this.age = age;
        this.nationality = nationality;
        // listă proprie și mutabilă: builder-ul trimite null, testele trimit List.of()
        this.policyList = policyList == null ? new ArrayList<>() : new ArrayList<>(policyList);
    }

    public Person() {
        this.policyList = new ArrayList<>();
    }

    /** Ține ambele capete ale relației sincronizate (în memorie). */
    public void addPolicy(Policy policy) {
        policyList.add(policy);
        policy.setCreatedBy(this);
    }
    public List<Policy> getPolicyList() {
        return policyList;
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

    public String getUserName() {
        return userName;
    }

    public String getLinkedBy() {
        return linkedBy;
    }

    public LocalDateTime getLinkedAt() {
        return linkedAt;
    }

    /** Leagă dosarul de contul clientului; cele trei câmpuri se schimbă împreună, niciodată separat. */
    public void linkAccount(String userName, String linkedBy, LocalDateTime linkedAt) {
        this.userName = userName;
        this.linkedBy = linkedBy;
        this.linkedAt = linkedAt;
    }

    // equals pe id: două entități noi (id null) nu sunt egale; instanceof acceptă proxy-urile Hibernate.
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Person other)) return false;
        return id != null && id.equals(other.getId());
    }

    // constant: nu se schimbă când persist() generează id-ul, deci entitatea rămâne găsibilă în HashSet
    @Override
    public int hashCode() {
        return Person.class.hashCode();
    }

    // fără relații: fără recursivitate și fără lazy loading ascuns în loguri
    @Override
    public String toString() {
        return "Person{id=" + id + ", name='" + name + "', age=" + age + ", nationality='" + nationality + "'}";
    }
}
