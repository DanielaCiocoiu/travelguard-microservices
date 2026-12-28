package com.travelguard.repository;

import com.travelguard.model.Person;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.util.List;
import java.util.Optional;


public interface PersonRepository extends JpaRepository<Person, Integer>, PagingAndSortingRepository<Person, Integer> {

    // PersonDto conține polițele: le aducem în același SELECT (left join), nu câte un query pe persoană.
    // Nu pe variantele cu Pageable: JOIN pe o colecție + paginare = Hibernate paginează în memorie.
    @Override
    @EntityGraph(attributePaths = "policyList")
    List<Person> findAll();

    @Override
    @EntityGraph(attributePaths = "policyList")
    Optional<Person> findById(Integer id);

    Page<Person> findPersonsByNationality(String nationality, Pageable pageable);

    boolean existsByUserName(String userName);

    Optional<Person> findByUserName(String userName);
}
