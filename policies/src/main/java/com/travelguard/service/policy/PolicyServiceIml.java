package com.travelguard.service.policy;

import com.travelguard.dto.PolicyDto;
import com.travelguard.error.person.PersonAgeException;
import com.travelguard.error.person.PersonNotFoundException;
import com.travelguard.error.policy.PolicyNotFoundException;
import com.travelguard.mappers.PolicyMapper;
import com.travelguard.model.Person;
import com.travelguard.model.Policy;
import com.travelguard.model.Type;
import com.travelguard.repository.PolicyRepository;
import com.travelguard.service.person.PersonServiceIml;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class PolicyServiceIml implements PolicyService {

    private static final int MIN_INSURABLE_AGE = 18;
    private static final int MAX_INSURABLE_AGE = 60;

    private final PolicyRepository policyRepository;
    private final PersonServiceIml personServiceIml;

    private final PolicyMapper policyMapper;

    public PolicyServiceIml(PolicyRepository policyRepository, PersonServiceIml personServiceIml, PolicyMapper policyMapper) {
        this.policyRepository = policyRepository;
        this.personServiceIml = personServiceIml;
        this.policyMapper = policyMapper;
    }

    @Override
    public List<Policy> findAll() {
        return policyRepository.findAll();
    }

    @Override
    public Policy findById(Integer theId) {
        return policyRepository.findById(theId)
                .orElseThrow(() -> new PolicyNotFoundException("Policy id not found - " + theId));
    }

    @Override
    public Policy issue(Policy policy) {
        // Fără cascade pe createdBy: polița trebuie să trimită la o persoană existentă.
        // findById dă 404 (PersonNotFoundException) în loc de un FK violation (500) la flush.
        Integer personId = policy.getCreatedBy() == null ? null : policy.getCreatedBy().getId();
        if (personId == null) {
            throw new PersonNotFoundException("A policy must reference an existing person (personId is missing)");
        }
        Person person = personServiceIml.findById(personId);
        checkInsurableAge(person);

        policy.setCreatedBy(person);
        return policyRepository.save(policy);
    }

    // Modificarea nu re-verifică vârsta: un client asigurat la 60 de ani rămâne asigurat și la 61.
    // Polița trebuie să existe (404); altfel un PUT cu id inexistent ar emite o poliță pe ocolite.
    @Override
    public Policy update(Integer id, PolicyDto request) {
        if (id == null) {
            throw new PolicyNotFoundException("Policy id is missing");
        }
        Policy policy = findById(id);

        if (request.getPersonId() == null) {
            throw new PersonNotFoundException("A policy must reference an existing person (personId is missing)");
        }
        // Mutarea poliței pe alt client e, ca risc, o emitere nouă: regula de vârstă se aplică din nou.
        if (!request.getPersonId().equals(policy.getCreatedBy().getId())) {
            Person newOwner = personServiceIml.findById(request.getPersonId());
            checkInsurableAge(newOwner);
            policy.setCreatedBy(newOwner);
        }

        policy.setEligibility(request.getEligibility());
        policy.setValidity(request.isValidity());
        policy.setType(request.getType());
        policy.setBenefitAndLimit(request.getBenefitAndLimit());
        policy.setPrice(request.getPrice());
        policy.setIssueDate(request.getIssueDate());
        policy.setLastDayCoveragePeriod(request.getLastDayCoveragePeriod());
        return policy;   // managed: dirty checking scrie UPDATE-ul la commit, fără save()
    }

    @Override
    public Policy updatePrice(Integer id, double price) {
        Policy policy = findById(id);
        policy.setPrice(price);
        return policy;
    }

    // Regulă de subscriere: decide cine poate cumpăra o poliță, nu cine poate exista ca persoană.
    private void checkInsurableAge(Person person) {
        int age = person.getAge();
        if (age < MIN_INSURABLE_AGE || age > MAX_INSURABLE_AGE) {
            throw new PersonAgeException("A policy can only be issued to a person aged "
                    + MIN_INSURABLE_AGE + " to " + MAX_INSURABLE_AGE);
        }
    }

    @Override
    public Boolean deleteById(Integer theId) {
        Optional<Policy> optionalPolicy = policyRepository.findById(theId);
        if (optionalPolicy.isPresent()) {
            policyRepository.delete(optionalPolicy.get());
            return true;
        }
        throw new PolicyNotFoundException("Did not find policy with Id: " + theId);
    }

    @Override
    public List<Policy> findPolicyByPriceBefore(double price) {
        return policyRepository.findPolicyByPriceBefore(price);
    }

    @Override
    public List<Policy> findAllByPrice() {
        return policyRepository.findAll()
                .stream()
                .sorted(Comparator.comparing(Policy::getPrice))
                .collect(Collectors.toList());
    }

    @Override
    public List<Policy> findAllByValidity() {
        return policyRepository.findAll()
                .stream()
                .filter(Policy::isValidity).
                collect(Collectors.toList());
    }

    @Override
    public Map<Type, Long> findAllByType() {
        return policyRepository.findAll()
                .stream()
                .collect(Collectors.groupingBy(Policy::getType, Collectors.counting()));
    }

    @Override
    public ByteArrayInputStream exportExcel() {
        List<Policy> personList = policyRepository.findAll();
        PolicyExcel policyExcel = new PolicyExcel();
        return policyExcel.tutorialsToExcel(personList);
    }

    @Override
    public Iterable<Policy> getPoliciesInPages(Pageable pageable) {
        return policyRepository.findAll(pageable).getContent();
    }

    @Override
    public Map<Integer, Map<LocalDate, Integer>> getNumberOfPoliciesMadeByEachPersonEachMonthInGivenTimeInterval(
            LocalDate firstDate,
            LocalDate lastDate) {
        List<PolicyDto> listOfPoliciesFilteredByGivenDate =
                policyRepository
                        .findAll()
                        .stream()
                        .map(policyMapper::toDto)
                        .filter(policy -> policy.getIssueDate().toLocalDate().isAfter(firstDate)
                        && policy.getIssueDate().toLocalDate().isBefore(lastDate)).toList();

        Map<Integer, List<PolicyDto>> mapOfPolicyGroupByPerson = listOfPoliciesFilteredByGivenDate
                .stream()
                .collect(Collectors.groupingBy(PolicyDto::getPersonId));

        Map<Integer, List<LocalDate>> mapOfLocalDatesByPerson = new HashMap<>();
        for (int personId : mapOfPolicyGroupByPerson.keySet()) {
            List<PolicyDto> personPolicies = mapOfPolicyGroupByPerson.get(personId);
            List<LocalDate> dates = personPolicies.stream()
                    .map(PolicyDto::getIssueDate)
                    .map(LocalDateTime::toLocalDate)
                    .distinct()
                    .sorted()
                    .collect(Collectors.toList());
            mapOfLocalDatesByPerson.put(personId, dates);
        }

        Map<Integer, Map<LocalDate, Integer>> numberOfPoliciesMadeByEachPersonEveryMonth = new HashMap<>();
        for (int personId : mapOfPolicyGroupByPerson.keySet()) {
            List<PolicyDto> personPolicies = mapOfPolicyGroupByPerson.get(personId);
            List<LocalDate> dates = mapOfLocalDatesByPerson.get(personId);
            Map<LocalDate, Integer> numberOfPoliciesByMonth = new HashMap<>();
            for (LocalDate date : dates) {
                int count = (int) personPolicies.stream()
                        .filter(policy -> policy.getIssueDate().toLocalDate().equals(date))
                        .count();
                numberOfPoliciesByMonth.put(date, count);
            }
            numberOfPoliciesMadeByEachPersonEveryMonth.put(personId, numberOfPoliciesByMonth);
        }

        return numberOfPoliciesMadeByEachPersonEveryMonth;
    }

    @Override
    public Map<LocalDate, Integer> getNumberOfPoliciesMadeByEachPersonEachMonthInGivenTimeIntervalByPersonId(LocalDate firstDate,
                                                                                                             LocalDate lastDate,
                                                                                                             Integer personId) {
        List<PolicyDto> policyByPerson = policyRepository.getPolicyListByCreatedBy
                        (personServiceIml.findById(personId))
                .stream()
                .map(policyMapper::toDto)
                .toList();

        Map<LocalDate, Integer> resultingReport = new HashMap<>();

        policyByPerson.forEach(policyDto -> {
            LocalDate date = policyDto.getIssueDate().toLocalDate();
            if (date.isAfter(firstDate) && date.isBefore(lastDate)) {
                resultingReport.put(date, personId);
            }
        });
        return resultingReport;
    }


    // Rolul și proprietarul: username vine din JWT, deci clientul nu poate cere polițele altcuiva.
    @Transactional(readOnly = true)
    @Override
    public List<PolicyDto> findPoliciesOfAccount(String username) {
        Person person = personServiceIml.findByUserName(username);   // cont nelegat -> 404

        return policyRepository.getPolicyListByCreatedBy(person)     // WHERE person_id = ?
                .stream()
                .map(policyMapper::toDto)
                .toList();
    }
}
