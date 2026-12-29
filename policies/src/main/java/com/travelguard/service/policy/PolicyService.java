package com.travelguard.service.policy;

import com.travelguard.dto.PolicyDto;
import com.travelguard.model.Policy;
import com.travelguard.model.Type;
import org.springframework.data.domain.Pageable;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface PolicyService {

    List<Policy> findAll();

    List<Policy> findAllByPrice();

    List<Policy> findAllByValidity();

    Map<Type, Long> findAllByType();

    Policy findById(Integer theId);

    Policy issue(Policy policy);

    Policy update(Integer id, PolicyDto request);

    Policy updatePrice(Integer id, double price);

    Boolean deleteById(Integer theId);

    List<Policy> findPolicyByPriceBefore(double limit);

    ByteArrayInputStream exportExcel();

    Iterable<Policy> getPoliciesInPages(Pageable pageable);

    List<PolicyDto> findPoliciesOfAccount(String username);

    Map<Integer, Map<LocalDate, Integer>> getNumberOfPoliciesMadeByEachPersonEachMonthInGivenTimeInterval(LocalDate firstDate, LocalDate lastDate);

    Map<LocalDate, Integer> getNumberOfPoliciesMadeByEachPersonEachMonthInGivenTimeIntervalByPersonId(LocalDate firstDate, LocalDate lastDate, Integer personId);
}
