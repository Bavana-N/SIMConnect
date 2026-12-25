
package com.sim.portal.controller;

import com.sim.portal.dto.SimValidationRequest;
import com.sim.portal.dto.CreateSimRequest;
import com.sim.portal.dto.SimCustomerResponse;
import com.sim.portal.entity.SimOffers;
import com.sim.portal.entity.SimDetails;
import com.sim.portal.entity.Customer;
import com.sim.portal.repository.SimDetailsRepository;
import com.sim.portal.repository.CustomerRepository;
import com.sim.portal.service.SimService;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sims")
public class SimController {

    private final SimService simService;
    private final SimDetailsRepository simDetailsRepository;
    private final CustomerRepository customerRepository;

    public SimController(
            SimService simService,
            SimDetailsRepository simDetailsRepository,
            CustomerRepository customerRepository) {

        this.simService = simService;
        this.simDetailsRepository = simDetailsRepository;
        this.customerRepository = customerRepository;
    }

    @PostMapping
    public ResponseEntity<SimDetails> createSim(
            @Valid @RequestBody CreateSimRequest request) {

        return ResponseEntity.status(201)
                .body(simService.createSim(request));
    }

    @GetMapping
    public ResponseEntity<List<SimCustomerResponse>> getAllSims() {

        List<SimCustomerResponse> sims = simService.getAllSims()
                .stream()
                .map(sim -> {
                    Customer customer = customerRepository
                            .findFirstBySimId(sim.getSimId())
                            .orElse(null);

                    String customerName = customer == null
                            ? "Not Assigned"
                            : customer.getFirstName() + " "
                                    + customer.getLastName();

                    return new SimCustomerResponse(
                            sim.getSimId(),
                            sim.getSimNumber(),
                            sim.getServiceNumber(),
                            sim.getSimStatus(),
                            customerName
                    );
                })
                .toList();

        return ResponseEntity.ok(sims);
    }

    @PostMapping("/validate")
    public ResponseEntity<List<SimOffers>> validateSim(
            @Valid @RequestBody SimValidationRequest request,
            HttpSession session) {

        List<SimOffers> offers = simService.validateSim(request);

        SimDetails sim = simDetailsRepository
                .findBySimNumberAndServiceNumber(
                        request.simNumber(),
                        request.serviceNumber())
                .orElseThrow();

        session.setAttribute("activationSimId", sim.getSimId());
        session.removeAttribute("activationCustomerId");

        return ResponseEntity.ok(offers);
    }
}
