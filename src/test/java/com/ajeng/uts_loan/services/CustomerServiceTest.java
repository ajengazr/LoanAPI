package com.ajeng.uts_loan.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.ajeng.uts_loan.dto.CustomerRequest;
import com.ajeng.uts_loan.enums.CustomerType;
import com.ajeng.uts_loan.models.Customer;
import com.ajeng.uts_loan.repositories.CustomerRepository;
import com.ajeng.uts_loan.repositories.LoanRepository;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private LoanRepository loanRepository;

    private CustomerService customerService;

    @BeforeEach
    void setUp() {
        customerService = new CustomerService(customerRepository, loanRepository);
    }

    private Customer existing() {
        Customer customer = new Customer();
        customer.setCustomerId(1);
        customer.setAccountNumber("12345678");
        customer.setCustomerName("Dewi Lestari");
        customer.setCustomerType(CustomerType.BASIC);
        return customer;
    }

    private CustomerRequest request(String accountNumber) {
        return CustomerRequest.builder()
                .accountNumber(accountNumber)
                .customerName("Dewi Lestari")
                .customerType(CustomerType.PRIORITY)
                .build();
    }

    @Test
    @DisplayName("nomor rekening yang sudah dipakai nasabah lain ditolak saat update")
    void nomorRekeningGandaDitolak() {
        when(customerRepository.findById(1)).thenReturn(Optional.of(existing()));
        when(customerRepository.existsByAccountNumberAndCustomerIdNot("87654321", 1)).thenReturn(true);

        assertThatThrownBy(() -> customerService.update(1, request("87654321")))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);

        verify(customerRepository, never()).save(any());
    }

    @Test
    @DisplayName("nasabah boleh menyimpan nomor rekeningnya sendiri tanpa dianggap duplikat")
    void nomorRekeningSendiriDiterima() {
        Customer customer = existing();
        when(customerRepository.findById(1)).thenReturn(Optional.of(customer));
        when(customerRepository.existsByAccountNumberAndCustomerIdNot("12345678", 1)).thenReturn(false);
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(customerService.update(1, request("12345678")).getCustomerType())
                .isEqualTo(CustomerType.PRIORITY);
    }

    @Test
    @DisplayName("nasabah dengan riwayat pinjaman tidak boleh dihapus")
    void penghapusanDitolakBilaAdaPinjaman() {
        Customer customer = existing();
        when(customerRepository.findById(1)).thenReturn(Optional.of(customer));
        when(loanRepository.existsByCustomer(customer)).thenReturn(true);

        assertThatThrownBy(() -> customerService.delete(1))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("riwayat pinjaman");

        verify(customerRepository, never()).delete(any(Customer.class));
    }

    @Test
    @DisplayName("nasabah tak dikenal dibalas 404")
    void nasabahTidakDitemukan() {
        when(customerRepository.findById(404)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.findById(404))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }
}
