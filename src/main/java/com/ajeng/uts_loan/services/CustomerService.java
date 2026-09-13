package com.ajeng.uts_loan.services;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ajeng.uts_loan.dto.CustomerRequest;
import com.ajeng.uts_loan.dto.CustomerResponse;
import com.ajeng.uts_loan.dto.FindAllCustomerRequest;
import com.ajeng.uts_loan.models.Customer;
import com.ajeng.uts_loan.repositories.CustomerRepository;
import com.ajeng.uts_loan.repositories.LoanRepository;

import jakarta.persistence.criteria.Predicate;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final LoanRepository loanRepository;

    public CustomerService(CustomerRepository customerRepository, LoanRepository loanRepository) {
        this.customerRepository = customerRepository;
        this.loanRepository = loanRepository;
    }

    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        if (customerRepository.existsByAccountNumber(request.getAccountNumber())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Nomor rekening " + request.getAccountNumber() + " sudah terdaftar");
        }

        Customer customer = new Customer();
        apply(request, customer);

        return toCustomerResponse(customerRepository.save(customer));
    }

    @Transactional(readOnly = true)
    public CustomerResponse findById(Integer customerId) {
        return toCustomerResponse(requireCustomer(customerId));
    }

    /**
     * Pencarian nasabah.
     *
     * <p>Hasil kosong adalah hasil yang sah dan dibalas 200 dengan daftar kosong.
     * Versi sebelumnya melempar 404, yang membuat klien tidak bisa membedakan
     * "tidak ada yang cocok" dari "URL salah", dan merusak paging di halaman
     * terakhir.
     */
    @Transactional(readOnly = true)
    public Page<CustomerResponse> findAllCustomer(FindAllCustomerRequest request) {
        Specification<Customer> specification = (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (Objects.nonNull(request.getAccountNumber())) {
                predicates.add(builder.like(root.get("accountNumber"), "%" + request.getAccountNumber() + "%"));
            }

            if (Objects.nonNull(request.getCustomerName())) {
                predicates.add(builder.like(builder.lower(root.get("customerName")),
                        "%" + request.getCustomerName().toLowerCase(Locale.ROOT) + "%"));
            }

            if (Objects.nonNull(request.getCustomerType())) {
                predicates.add(builder.equal(root.get("customerType"), request.getCustomerType()));
            }

            return builder.and(predicates.toArray(new Predicate[0]));
        };

        Pageable pageable = PageRequest.of(request.getPage(), request.getSize(), Sort.by("customerId").descending());

        return customerRepository.findAll(specification, pageable).map(this::toCustomerResponse);
    }

    @Transactional
    public CustomerResponse update(Integer customerId, CustomerRequest request) {
        Customer customer = requireCustomer(customerId);

        // Keunikan tidak diperiksa pada versi sebelumnya, sehingga dua nasabah
        // bisa berbagi nomor rekening dan pencarian berdasarkan nomor itu
        // berubah menjadi galat 500 permanen.
        if (customerRepository.existsByAccountNumberAndCustomerIdNot(request.getAccountNumber(), customerId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Nomor rekening " + request.getAccountNumber() + " sudah dipakai nasabah lain");
        }

        apply(request, customer);

        return toCustomerResponse(customerRepository.save(customer));
    }

    /**
     * Penghapusan nasabah.
     *
     * <p>Ditolak bila nasabah masih punya pinjaman. Menghapus berantai akan ikut
     * memusnahkan riwayat keuangan, dan membiarkannya menabrak kunci asing
     * menghasilkan 500 — keduanya bukan perilaku yang pantas untuk sistem
     * pembiayaan, jadi kebijakannya dinyatakan eksplisit di sini.
     */
    @Transactional
    public void delete(Integer customerId) {
        Customer customer = requireCustomer(customerId);

        if (loanRepository.existsByCustomer(customer)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Nasabah tidak dapat dihapus karena masih memiliki riwayat pinjaman");
        }

        customerRepository.delete(customer);
    }

    Customer requireCustomer(Integer customerId) {
        return customerRepository.findById(customerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Nasabah dengan id " + customerId + " tidak ditemukan"));
    }

    private void apply(CustomerRequest request, Customer customer) {
        customer.setAccountNumber(request.getAccountNumber());
        customer.setCustomerName(request.getCustomerName().trim());
        customer.setPhone(blankToNull(request.getPhone()));
        customer.setAddress(blankToNull(request.getAddress()));
        customer.setCustomerType(request.getCustomerType());
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public CustomerResponse toCustomerResponse(Customer customer) {
        return CustomerResponse.builder()
                .customerId(customer.getCustomerId())
                .accountNumber(customer.getAccountNumber())
                .customerName(customer.getCustomerName())
                .phone(customer.getPhone())
                .address(customer.getAddress())
                .customerType(customer.getCustomerType())
                .build();
    }
}
