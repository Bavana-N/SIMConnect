package com.sim.portal.controller;

import com.sim.portal.entity.Customer;
import com.sim.portal.entity.CustomerAddress;
import com.sim.portal.entity.SimDetails;
import com.sim.portal.dto.*;
import com.sim.portal.exception.SimPortalException;
import com.sim.portal.repository.CustomerRepository;
import com.sim.portal.repository.SimDetailsRepository;
import com.sim.portal.service.CustomerService;
import com.sim.portal.service.AdminCustomerService;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customerService;
    private final AdminCustomerService adminCustomerService;
    private final CustomerRepository customerRepository;
    private final SimDetailsRepository simDetailsRepository;

    public CustomerController(
            CustomerService customerService,
            AdminCustomerService adminCustomerService,
            CustomerRepository customerRepository,
            SimDetailsRepository simDetailsRepository) {

        this.customerService = customerService;
        this.adminCustomerService = adminCustomerService;
        this.customerRepository = customerRepository;
        this.simDetailsRepository = simDetailsRepository;
    }

    // STEP 1: Validate basic customer details
    @PostMapping("/basic-validation")
    public ResponseEntity<MessageResponse> validateBasic(
            @Valid @RequestBody BasicDetailsRequest request,
            HttpSession session) {

        Object simId = session.getAttribute("activationSimId");

        if (simId == null) {
            throw new SimPortalException(
                    "Please validate your SIM first",
                    HttpStatus.CONFLICT);
        }

        MessageResponse result =
                customerService.validateBasicDetails(request);

        Customer customer = customerRepository
                .findByEmailAddressAndDateOfBirth(
                        request.email().trim(),
                        LocalDate.parse(request.dob()))
                .orElseThrow(() -> new SimPortalException(
                        "No customer found for these details",
                        HttpStatus.NOT_FOUND));

        if (!simId.equals(customer.getSimId())) {
            throw new SimPortalException(
                    "These customer details do not belong to the validated SIM",
                    HttpStatus.BAD_REQUEST);
        }

        session.setAttribute(
                "activationCustomerId",
                customer.getUniqueIdNumber());

        return ResponseEntity.ok(result);
    }

    // STEP 2: Validate personal details
    @PostMapping("/personal-validation")
    public ResponseEntity<MessageResponse> validatePersonal(
            @Valid @RequestBody PersonalDetailsRequest request,
            HttpSession session) {

        Customer customer = currentCustomer(session);

        if (!customer.getFirstName().equalsIgnoreCase(
                    request.firstName().trim())
                || !customer.getLastName().equalsIgnoreCase(
                    request.lastName().trim())
                || !customer.getEmailAddress().equalsIgnoreCase(
                    request.confirmEmail().trim())) {

            throw new SimPortalException(
                    "Personal details do not match the validated customer",
                    HttpStatus.BAD_REQUEST);
        }

        return ResponseEntity.ok(
                new MessageResponse(
                        "Customer personal details validated successfully"));
    }

    // STEP 3: Save customer address
    @PutMapping("/address")
    public ResponseEntity<CustomerAddress> updateAddress(
            @Valid @RequestBody AddressRequest request,
            HttpSession session) {

        Customer customer = currentCustomer(session);

        AddressRequest updatedRequest = new AddressRequest(
                request.addressId(),
                customer.getUniqueIdNumber(),
                request.address(),
                request.city(),
                request.pincode(),
                request.state()
        );

        return ResponseEntity.ok(
                customerService.saveOrUpdateAddress(updatedRequest));
    }

    // STEP 4: Validate ID proof and activate SIM
    @PostMapping("/id-validation")
    public ResponseEntity<MessageResponse> validateIdProof(
            @Valid @RequestBody IdProofRequest request,
            HttpSession session) {

        Customer customer = currentCustomer(session);

        if (!customer.getUniqueIdNumber().equals(
                request.uniqueIdNumber().trim())) {

            throw new SimPortalException(
                    "Identity number does not match the validated customer",
                    HttpStatus.BAD_REQUEST);
        }

        MessageResponse result =
                customerService.validateIdProofAndActivate(request);

        session.removeAttribute("activationCustomerId");
        session.removeAttribute("activationSimId");

        return ResponseEntity.ok(result);
    }

    // Existing customer creation endpoint
    @PostMapping
    public ResponseEntity<Customer> createCustomer(
            @Valid @RequestBody Customer customer) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(customerService.createCustomer(customer));
    }

    // ADMIN: ADD CUSTOMER
    @PostMapping("/admin")
    public ResponseEntity<Customer> addAdminCustomer(
            @Valid @RequestBody CreateCustomerRequest request) {

        Customer customer =
                adminCustomerService.createCustomer(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(customer);
    }

    // ADMIN: UPDATE CUSTOMER
    @PutMapping("/{uniqueId}")
    public ResponseEntity<Customer> updateAdminCustomer(
            @PathVariable String uniqueId,
            @Valid @RequestBody CreateCustomerRequest request) {

        return ResponseEntity.ok(
                adminCustomerService.updateCustomer(
                        uniqueId,
                        request));
    }

    // ADMIN: DELETE CUSTOMER
    @DeleteMapping("/{uniqueId}")
    public ResponseEntity<MessageResponse> deleteAdminCustomer(
            @PathVariable String uniqueId) {

        adminCustomerService.deleteCustomer(uniqueId);

        return ResponseEntity.ok(
                new MessageResponse(
                        "Customer deleted successfully"));
    }

    // ADMIN: GET ALL CUSTOMERS
    @GetMapping
    public ResponseEntity<List<CustomerSimResponse>> getAllCustomers() {

        List<CustomerSimResponse> customers = customerRepository.findAll()
                .stream()
                .map(customer -> {

                    SimDetails sim = customer.getSimId() == null
                            ? null
                            : simDetailsRepository.findById(
                                    customer.getSimId()).orElse(null);

                    CustomerAddress address =
                            customer.getCustomerAddress();

                    return new CustomerSimResponse(
                            customer.getUniqueIdNumber(),
                            customer.getFirstName(),
                            customer.getLastName(),
                            customer.getEmailAddress(),
                            customer.getDateOfBirth(),
                            customer.getSimId(),
                            sim == null ? null : sim.getSimNumber(),
                            sim == null ? null : sim.getServiceNumber(),
                            sim == null ? null : sim.getSimStatus(),
                            customer.getState(),
                            customer.getIdType(),
                            address == null ? null : address.getAddress(),
                            address == null ? null : address.getCity(),
                            address == null ? null : address.getPincode(),
                            address == null ? null : address.getState()
                    );
                })
                .toList();

        return ResponseEntity.ok(customers);
    }

    // Get currently verified customer from session
    private Customer currentCustomer(HttpSession session) {

        Object customerId =
                session.getAttribute("activationCustomerId");

        if (customerId == null) {
            throw new SimPortalException(
                    "Complete SIM and basic verification first",
                    HttpStatus.CONFLICT);
        }

        return customerRepository.findById(customerId.toString())
                .orElseThrow(() -> new SimPortalException(
                        "Validated customer record was not found",
                        HttpStatus.NOT_FOUND));
    }
}