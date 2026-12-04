package com.travelguard.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelguard.dto.PolicyDto;
import com.travelguard.mappers.PolicyMapperImpl;
import com.travelguard.model.BenefitAndLimit;
import com.travelguard.model.Person;
import com.travelguard.model.Policy;
import com.travelguard.model.Type;
import com.travelguard.service.policy.PolicyExcel;
import com.travelguard.service.policy.PolicyService;
import org.aspectj.lang.annotation.Before;
import org.junit.BeforeClass;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Spy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;
import static org.springframework.test.annotation.DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(SpringExtension.class)
@WebMvcTest(value = PolicyController.class)
// teste de logica a controllerului: filtrele de securitate sunt oprite intentionat.
// Regulile de acces (401/403 pe roluri) sunt testate separat in PolicySecurityTest.
@AutoConfigureMockMvc(addFilters = false)
@DirtiesContext(classMode = AFTER_EACH_TEST_METHOD)
public class PolicyControllerTests {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PolicyService policyService;
    @SpyBean
    private PolicyMapperImpl policyMapper;

    @Spy
    @InjectMocks
    private PolicyController policyController;
    @Autowired
    private ObjectMapper objectMapper;
    private List<PolicyDto> policyDtos;
    private static PolicyDto policyDto;
    private PolicyExcel policyExcel;
    private static Person person, person1, person2;
    private static Policy policyOb, policyOb1, policyOb2;
    private static List<Policy> policyList;
    private InputStream inputStream;

    @BeforeAll
    static void initBeforeAll() {
        person = Setup.personBuilder("Maria", 22, "romanian", List.of());
        person1 = Setup.personBuilder("Irina", 50, "american", List.of());
        person2 = Setup.personBuilder("Iona", 22, "romanian", List.of());
        policyOb = Setup.policyBuilder(1, true, Type.MISSIONARY_INSURANCE, BenefitAndLimit.LAISURE_ACTIVITIES, 150.0,
                LocalDateTime.of(2022, 1, 1, 0, 0), LocalDateTime.of(
                        2022, 12, 31, 0, 0), List.of(person1));
        policyOb1 = Setup.policyBuilder(2, true, Type.GROUP_TRAVEL_INSURANCE, BenefitAndLimit.SPORTS, 160.00, LocalDateTime.of(
                2022, 12, 31, 0, 0), LocalDateTime.of(2022, 1, 1, 0, 0), List.of(person1));
        policyOb2 = Setup.policyBuilder(3, true, Type.BUSINESS_TRAVEL_INSURANCE, BenefitAndLimit.HAZARDOUS_WORK, 170.00, LocalDateTime.of(
                2022, 12, 31, 0, 0), LocalDateTime.of(2022, 1, 1, 0, 0), List.of(person2));
        policyDto = new PolicyDto(1, true, Type.MISSIONARY_INSURANCE, BenefitAndLimit.LAISURE_ACTIVITIES, 150.0, LocalDateTime.of(
                2022, 1, 1, 0, 0), LocalDateTime.of(2022, 12, 31, 0, 0), List.of(person1), Person.builder().build(), 1);
    }

    @BeforeEach
    public void beforeEachTestExecution() {
        policyList = List.of();
        policyDtos = new ArrayList<>();
        objectMapper = new ObjectMapper();
        policyDto = new PolicyDto();
        policyExcel = new PolicyExcel();
    }

    @Before("")
    public void before() {
        mockMvc = MockMvcBuilders.standaloneSetup(policyController).build();
        inputStream = policyController.getClass().getClassLoader().getResourceAsStream("persons.xlsx");
    }


    @BeforeClass
    public static void disableTestsOnCiServer() {
        String profilesFromConsole = System.getProperty("spring.profiles.active", "");
        Assumptions.assumeFalse(profilesFromConsole.contains("flyway"));
    }

    @Test
    @WithMockUser(username = "Vasia", password = "12345678", roles = {"admin"})
    public void whenGetMethodListAllPolicies_() throws Exception {
        policyList = List.of(policyOb, policyOb1, policyOb2);
        policyDtos = policyMapper.toDtoList(policyList);
        given(policyService
                .findAll())
                .willReturn(policyList);
        when(policyMapper.toDtoList(policyList)).thenReturn(policyDtos);

        mockMvc.perform(get("/api/policies")
                        .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isOk())
                .andReturn();
    }

    @Test
    @WithMockUser(username = "Vasia", password = "12345678", roles = {"admin"})
    public void whenGetMethodListPolicyById() throws Exception {
        Policy policy3 = policyOb1;
        policy3.setId(1);
        policyDto = policyMapper.toDto(policy3);
        given(policyService.findById(policyDto.getPolicyId())).willReturn(policy3);
        mockMvc.perform(get("/api/policy/" + policy3.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isOk());
        verify(policyService, times(2)).findById(1);
    }

    @Test
    @WithMockUser(username = "Vasia", password = "12345678", roles = {"admin"})
    public void whenGetPolicies_NoPoliciesReturn() throws Exception {
        when(policyService.findAll()).thenReturn(policyList);
        mockMvc.perform(get("/api/policies")
                        .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isNotFound());
        verify(policyService, times(1)).findAll();
    }

    @Test
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.BEFORE_METHOD)
     public void testAddPolicy() throws Exception {
        Policy newOb = new Policy(0, 1, true, Type.MISSIONARY_INSURANCE, BenefitAndLimit.LAISURE_ACTIVITIES, 150.0,
                null, null, List.of(person1), new Person());
        mockMvc.perform(MockMvcRequestBuilders.post("/api/policy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJsonString(newOb))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated());
    }


    @Test
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.AFTER_METHOD)
    public void testUpdatePolicy() throws Exception {
        Policy newOb = new Policy(0, 1, true, Type.MISSIONARY_INSURANCE, BenefitAndLimit.LAISURE_ACTIVITIES, 150.0,
                null, null, List.of(person1), new Person());
        mockMvc.perform(MockMvcRequestBuilders.put("/api/policy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJsonString(newOb))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    public static String asJsonString(final Object obj) {
        try {
            return new ObjectMapper().writeValueAsString(obj);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void testDeletePolicy() throws Exception {
        int id = 1;
        Policy policy3 = policyOb1;
        policy3.setId(1);
        policyDto = policyMapper.toDto(policy3);
        given(policyService.findById(policyDto.getPolicyId())).willReturn(policy3);
        mockMvc.perform(delete("/api/policy/" + id))
                .andExpect(status().isOk());
        verify(policyService, times(1)).findById(1);
        verify(policyService, times(1)).deleteById(1);
    }


    @Test
    public void testDownloadFile() throws Exception {
        List<Policy> people = new ArrayList<>();
        people.add(policyOb);
        when(policyService.findAll()).thenReturn(people);

        ByteArrayInputStream in = policyExcel.tutorialsToExcel(people);
        when(policyService.exportExcel()).thenReturn(in);
        MvcResult result = mockMvc
                .perform(get("/api/exportToExcel")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM))
                .andExpect(status()
                        .is(200))
                .andReturn();
        assertNotNull(result);
        assertEquals(200, result.getResponse().getStatus());
        assertEquals("application/vnd.ms-excel", result.getResponse().getContentType());
    }

    @Test
    public void testExportExcelIsNull() {
        List<Policy> policyList = new ArrayList<>();
        when(policyService.findAll()).thenReturn(policyList);
        ByteArrayInputStream in = policyExcel.tutorialsToExcel(policyList);
        assertNotNull(in);
    }

    @Test
    public void testExportExcelFindAllPolicies() {
        policyList = List.of(policyOb, policyOb1, policyOb2);
        when(policyService.findAll()).thenReturn(policyList);
        ByteArrayInputStream in = policyExcel.tutorialsToExcel(policyList);
        assertEquals(3, policyList.size());
    }
}
