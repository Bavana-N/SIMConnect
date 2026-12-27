
package com.sim.portal.service;

import com.sim.portal.dto.CreateCustomerRequest;
import com.sim.portal.entity.Customer;
import com.sim.portal.entity.CustomerAddress;
import com.sim.portal.entity.CustomerIdentity;
import com.sim.portal.entity.SimDetails;
import com.sim.portal.exception.SimPortalException;
import com.sim.portal.repository.CustomerAddressRepository;
import com.sim.portal.repository.CustomerIdentityRepository;
import com.sim.portal.repository.CustomerRepository;
import com.sim.portal.repository.SimDetailsRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminCustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerIdentityRepository identityRepository;
    private final CustomerAddressRepository addressRepository;
    private final SimDetailsRepository simRepository;

    public AdminCustomerService(
            CustomerRepository customerRepository,
            CustomerIdentityRepository identityRepository,
            CustomerAddressRepository addressRepository,
            SimDetailsRepository simRepository) {

        this.customerRepository = customerRepository;
        this.identityRepository = identityRepository;
        this.addressRepository = addressRepository;
        this.simRepository = simRepository;
    }

    // ADD CUSTOMER
    @Transactional
    public Customer createCustomer(CreateCustomerRequest request) {

        String uniqueId = request.uniqueIdNumber().trim();

        if (customerRepository.existsById(uniqueId)
                || identityRepository.existsById(uniqueId)) {

            throw new SimPortalException(
                    "Customer already exists with this identity number",
                    HttpStatus.CONFLICT);
        }

        Customer customer = new Customer();

        customer.setUniqueIdNumber(uniqueId);

        applyCustomerDetails(customer, request, null);

        return saveCustomerAndIdentity(customer);
    }

    // EDIT CUSTOMER
    @Transactional
    public Customer updateCustomer(
            String uniqueId,
            CreateCustomerRequest request) {

        Customer customer = customerRepository.findById(uniqueId)
                .orElseThrow(() -> new SimPortalException(
                        "Customer not found",
                        HttpStatus.NOT_FOUND));

        if (!uniqueId.equals(request.uniqueIdNumber().trim())) {
            throw new SimPortalException(
                    "Identity number cannot be changed",
                    HttpStatus.BAD_REQUEST);
        }

        applyCustomerDetails(
                customer,
                request,
                uniqueId);

        return saveCustomerAndIdentity(customer);
    }

    // DELETE CUSTOMER
    @Transactional
    public void deleteCustomer(String uniqueId) {

        Customer customer = customerRepository.findById(uniqueId)
                .orElseThrow(() -> new SimPortalException(
                        "Customer not found",
                        HttpStatus.NOT_FOUND));

        // Remove matching identity record
        identityRepository.findById(uniqueId)
                .ifPresent(identityRepository::delete);

        // Make the customer's SIM inactive and unassigned
        if (customer.getSimId() != null) {

            simRepository.findById(customer.getSimId())
                    .ifPresent(sim -> {
                        sim.setSimStatus("inactive");
                        simRepository.save(sim);
                    });
        }

        customerRepository.delete(customer);
    }

    // APPLY CUSTOMER AND ADDRESS DETAILS
    private void applyCustomerDetails(
            Customer customer,
            CreateCustomerRequest request,
            String currentUniqueId) {

        if (request.firstName() == null
                || request.firstName().isBlank()
                || request.lastName() == null
                || request.lastName().isBlank()
                || request.emailAddress() == null
                || request.emailAddress().isBlank()
                || request.dateOfBirth() == null
                || request.idType() == null
                || request.idType().isBlank()
                || request.address() == null
                || request.address().isBlank()
                || request.city() == null
                || request.city().isBlank()
                || request.pincode() == null
                || !request.pincode().matches("\\d{6}")
                || request.state() == null
                || request.state().isBlank()
                || request.simId() == null) {

            throw new SimPortalException(
                    "Please provide all required customer details",
                    HttpStatus.BAD_REQUEST);
        }

        SimDetails sim = simRepository.findById(request.simId())
                .orElseThrow(() -> new SimPortalException(
                        "Selected SIM was not found",
                        HttpStatus.NOT_FOUND));

        // Do not allow one SIM to be assigned to multiple customers
        customerRepository.findFirstBySimId(request.simId())
                .ifPresent(existing -> {
                    if (currentUniqueId == null
                            || !existing.getUniqueIdNumber()
                                    .equals(currentUniqueId)) {

                        throw new SimPortalException(
                                "This SIM is already assigned to another customer",
                                HttpStatus.CONFLICT);
                    }
                });

        if (currentUniqueId == null
                && "active".equalsIgnoreCase(sim.getSimStatus())) {

            throw new SimPortalException(
                    "An active SIM cannot be assigned to a new customer",
                    HttpStatus.CONFLICT);
        }

        customer.setFirstName(request.firstName().trim());
        customer.setLastName(request.lastName().trim());
        customer.setEmailAddress(request.emailAddress().trim());
        customer.setDateOfBirth(request.dateOfBirth());
        customer.setIdType(request.idType().trim());
        customer.setState(request.state().trim());
        customer.setSimId(request.simId());

        CustomerAddress address = customer.getCustomerAddress();

        if (address == null) {
            address = new CustomerAddress();
        }

        address.setAddress(request.address().trim());
        address.setCity(request.city().trim());
        address.setPincode(request.pincode().trim());
        address.setState(request.state().trim());

        CustomerAddress savedAddress =
                addressRepository.save(address);

        customer.setCustomerAddress(savedAddress);
    }

    // SAVE CUSTOMER AND KEEP IDENTITY TABLE IN SYNC
    private Customer saveCustomerAndIdentity(Customer customer) {

        Customer savedCustomer = customerRepository.save(customer);

        CustomerIdentity identity = identityRepository
                .findById(savedCustomer.getUniqueIdNumber())
                .orElseGet(CustomerIdentity::new);

        identity.setUniqueIdNumber(
                savedCustomer.getUniqueIdNumber());

        identity.setFirstName(savedCustomer.getFirstName());
        identity.setLastName(savedCustomer.getLastName());
        identity.setEmailAddress(savedCustomer.getEmailAddress());
        identity.setDateOfbirth(savedCustomer.getDateOfBirth());
        identity.setState(savedCustomer.getState());

        identityRepository.save(identity);

        return savedCustomer;
    }
}