package com.travelguard.service;

import com.travelguard.client.PoliciesServiceClient;
import com.travelguard.dto.PolicyDto;
import com.travelguard.exception.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Service
public class RestTemplateService {
    RestTemplateRepository restTemplateRepository;
    RestTemplate restTemplate;


    @Autowired
    private final PoliciesServiceClient policiesServiceClient;

    @Autowired
    public RestTemplateService(RestTemplateRepository restTemplateRepository, RestTemplateBuilder restTemplateBuilder, PoliciesServiceClient policiesServiceClient) {
        this.restTemplateRepository = restTemplateRepository;
        restTemplate = restTemplateBuilder
                .errorHandler(new NotFoundException.RestTemplateResponseErrorHandler())
                .build();
        this.policiesServiceClient = policiesServiceClient;
    }

    public List<PolicyDto> allListPolicies() {
        return policiesServiceClient.fetchAllPolicies();
    }

    public PolicyDto getPolicyById(int id) {
          return policiesServiceClient.fetchPolicyById(id);
    }

    public PolicyDto createPolicy(PolicyDto policyDto) {
        return policiesServiceClient.createPolicy(policyDto);
    }

    public void updatePolicy(PolicyDto policyDto) {
        policiesServiceClient.updatePolicy(policyDto);
    }

    public void deletePolicyById(int id) {
          policiesServiceClient.deletePolicy(id);
    }
}

