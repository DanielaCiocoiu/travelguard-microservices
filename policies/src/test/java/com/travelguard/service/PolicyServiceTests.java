package com.travelguard.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelguard.controller.Setup;
import com.travelguard.dto.PolicyDto;
import com.travelguard.error.person.PersonAgeException;
import com.travelguard.error.person.PersonNotFoundException;
import com.travelguard.mappers.PolicyMapper;
import com.travelguard.model.BenefitAndLimit;
import com.travelguard.model.Person;
import com.travelguard.model.Policy;
import com.travelguard.model.Type;
import com.travelguard.repository.PolicyRepository;
import com.travelguard.service.person.PersonServiceIml;
import com.travelguard.service.policy.PolicyServiceIml;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
public class PolicyServiceTests {

    @Mock
    PolicyRepository policyRepository;
    @Mock
    private PolicyMapper policyMapper;
    @InjectMocks
    private PolicyServiceIml policyServiceIml;
    @Mock
    private PersonServiceIml personServiceIml;
    private  Policy policy, policy1, policy2;
    private  Person person, person1, person2;
    private List<Policy> policyList;
    private List<PolicyDto> policyDtos;
    private ObjectMapper objectMapper;
    private PolicyDto policyDto;


    @BeforeEach
    void initBeforeEach() {
        person = Setup.personBuilder("Maria", 22, "spanish", List.of());
        person1 = Setup.personBuilder("Irina", 50, "american", List.of());
        person2 = Setup.personBuilder("Iona", 22, "romanian", List.of());
        policy = Setup.policyBuilder(1, true, Type.MISSIONARY_INSURANCE, BenefitAndLimit.LAISURE_ACTIVITIES, 150.0, LocalDateTime.of(2022, 1, 1, 0, 0), LocalDateTime.of(2022, 12, 31, 0, 0));
        policy1 = Setup.policyBuilder(2, true, Type.GROUP_TRAVEL_INSURANCE, BenefitAndLimit.SPORTS, 160.00, LocalDateTime.of(2022, 12, 31, 0, 0), LocalDateTime.of(2022, 1, 1, 0, 0));
        policy2 = Setup.policyBuilder(3, true, Type.BUSINESS_TRAVEL_INSURANCE, BenefitAndLimit.HAZARDOUS_WORK, 170.00, LocalDateTime.of(2022, 12, 31, 0, 0), LocalDateTime.of(2022, 1, 1, 0, 0));

        policyDto = new PolicyDto(1, true, Type.MISSIONARY_INSURANCE, BenefitAndLimit.LAISURE_ACTIVITIES, 150.0, LocalDateTime.of(2022, 1, 1, 0, 0), LocalDateTime.of(2022, 12, 31, 0, 0), 1);
    }

    @BeforeEach
    public void beforeEachTestExecution() {
        policyList = List.of();
        policyDtos = new ArrayList<>();
        objectMapper = new ObjectMapper();
        policyDto = new PolicyDto();
    }

    @Test
    public void shouldReturnAllPolicies() {
        policyList = List.of(policy, policy1, policy2);
        given(policyRepository.findAll()).willReturn(policyList);
        List<Policy> expected = policyServiceIml.findAll();
        assertEquals(expected, policyList);
        verify(policyRepository, times(1)).findAll();
    }

    @Test
    void whenGetAllPoliciesReturnEmptyList() {
        when(policyRepository.findAll()).thenReturn(policyList);
        assertThat(policyServiceIml.findAll()).isEqualTo(policyList);
    }

    @Test
    public void shouldReturnPolicyFindById() {
        Policy policy = policy1;
        policy.setId(2);
        when(policyRepository.findById(policy.getId())).thenReturn(Optional.of(policy));
        Policy expected = policyServiceIml.findById(2);
        assertEquals(expected, policy);
        verify(policyRepository, times(1)).findById(2);
    }

    @Test
    public void whenSavePolicy_shouldReturnPolicy() {
        Policy policy = policy1;
        when(personServiceIml.findById(1)).thenReturn(person); // proprietarul din fixture are id 1
        when(policyRepository.save(ArgumentMatchers.any(Policy.class))).thenReturn(policy);
        Policy created = policyServiceIml.issue(policy);
        assertThat(created.getId()).isSameAs(policy.getId());
        verify(policyRepository).save(policy);
    }

    @Test
    public void whenGivenId_shouldDeletePolicy_ifFound() {
        var policy = policy1;
        policy.setId(2);
        when(policyRepository.findById(policy.getId())).thenReturn(Optional.of(policy));
        policyServiceIml.deleteById(policy.getId());
        verify(policyRepository).findById(policy.getId());
    }

    @Test
    public void whenUpdatePolicy_shouldChangeManagedPolicy_withoutSave() {
        when(policyRepository.findById(2)).thenReturn(Optional.of(policy1));
        PolicyDto request = new PolicyDto(2, true, Type.GROUP_TRAVEL_INSURANCE, BenefitAndLimit.SPORTS, 250.0,
                LocalDateTime.of(2022, 1, 1, 0, 0), LocalDateTime.of(2022, 12, 31, 0, 0), 1);

        Policy updated = policyServiceIml.update(2, request);

        assertThat(updated).isSameAs(policy1);
        assertThat(updated.getPrice()).isEqualTo(250.0);
        verify(policyRepository, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(ints = {17, 61})
    void issue_justOutsideAgeLimits_isRejected_andNotSaved(int age) {
        when(personServiceIml.findById(1)).thenReturn(Setup.personBuilder("Maria", age, "spanish", List.of()));

        assertThrows(PersonAgeException.class, () -> policyServiceIml.issue(policy1));
        verify(policyRepository, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(ints = {18, 60})
    void issue_exactlyAtAgeLimits_isSaved(int age) {
        when(personServiceIml.findById(1)).thenReturn(Setup.personBuilder("Maria", age, "spanish", List.of()));

        policyServiceIml.issue(policy1);

        verify(policyRepository).save(policy1);
    }

    @Test
    public void whenSavePolicyWithoutPerson_shouldThrowAndNotSave() {
        Policy policy = policy1.toBuilder().createdBy(null).build();

        // fără cascade, o poliță fără proprietar ar pica la flush cu FK violation (500); aici e 404 clar
        assertThrows(PersonNotFoundException.class, () -> policyServiceIml.issue(policy));
        verify(policyRepository, never()).save(any());
    }

    @Test
    public void testExportExcel() throws IOException {
        policyList = List.of(policy, policy1, policy2);
        when(policyRepository.findAll()).thenReturn(policyList);

        try (XSSFWorkbook workbook = new XSSFWorkbook(policyServiceIml.exportExcel())) {
            Sheet sheet = workbook.getSheetAt(0);

            assertEquals("Travel insurance policies", sheet.getSheetName());
            assertEquals(4, sheet.getPhysicalNumberOfRows()); // 1 header + 3 policies
            assertEquals(Type.MISSIONARY_INSURANCE.toString(), sheet.getRow(1).getCell(3).getStringCellValue());
            assertEquals(160.0, sheet.getRow(2).getCell(5).getNumericCellValue());

            // datele vin din fixture-ul policy1 (Setup.policyBuilder): issue 2022-12-31, last day 2022-01-01
            Cell issueDate = sheet.getRow(2).getCell(6);
            assertEquals(LocalDateTime.of(2022, 12, 31, 0, 0), issueDate.getLocalDateTimeCellValue());
            assertEquals("yyyy-mm-dd", issueDate.getCellStyle().getDataFormatString());
            assertEquals(LocalDateTime.of(2022, 1, 1, 0, 0), sheet.getRow(2).getCell(7).getLocalDateTimeCellValue());
        }
    }

    @Test
    public void testGetNumberOfPoliciesMadeByEachPersonEachMonthInGivenTimeIntervalByPersonId() {
        // Arrange
        person = new Person(1, "Maria", 22, "romanian", List.of());
        policy = new Policy(1, true, Type.MISSIONARY_INSURANCE, BenefitAndLimit.LAISURE_ACTIVITIES, 150.0,
                LocalDateTime.of(2022, 1, 1, 0, 0), LocalDateTime.of(2022, 12, 31, 0, 0),
                person);
        policyDto = new PolicyDto(1, 1, true, Type.MISSIONARY_INSURANCE, BenefitAndLimit.LAISURE_ACTIVITIES, 150.0,
                LocalDateTime.of(2022, 1, 1, 0, 0), LocalDateTime.of(2022, 12, 31, 0, 0), 1);

        LocalDate firstDate = LocalDate.of(2022, 1, 1);
        LocalDate lastDate = LocalDate.of(2022, 12, 31);

        when(personServiceIml.findById(any())).thenReturn(person);
        when(policyRepository.getPolicyListByCreatedBy(any())).thenReturn(List.of(policy));
        when(policyMapper.toDto(policy)).thenReturn(policyDto);

        // Act
        Map<LocalDate, Integer> expectedResult = policyServiceIml.getNumberOfPoliciesMadeByEachPersonEachMonthInGivenTimeIntervalByPersonId
                (firstDate, lastDate, person.getId());
        // Assert
        assertNotNull(expectedResult);
        assertEquals(expectedResult.get(firstDate), expectedResult.get(lastDate));
        verify(personServiceIml, times(1)).findById(person.getId());
    }
}

