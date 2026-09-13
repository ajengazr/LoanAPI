package com.ajeng.uts_loan.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.ajeng.uts_loan.dto.CustomerRequest;
import com.ajeng.uts_loan.dto.LoanRequest;
import com.ajeng.uts_loan.dto.LoginRequest;
import com.ajeng.uts_loan.dto.PaymentRequest;
import com.ajeng.uts_loan.dto.RegisterUserRequest;
import com.ajeng.uts_loan.enums.CustomerType;
import com.ajeng.uts_loan.enums.PaymentMethod;
import com.ajeng.uts_loan.enums.Role;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Pemeriksaan lapisan autentikasi dari sisi HTTP.
 *
 * <p>Inilah bukti bahwa temuan terberat sudah tertutup: sebelum perubahan ini,
 * seluruh endpoint di bawah dapat dipanggil tanpa kredensial apa pun.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityFlowTest {

    private static final AtomicInteger SEQUENCE = new AtomicInteger(10_000_000);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String nextAccountNumber() {
        return String.valueOf(SEQUENCE.incrementAndGet());
    }

    private String officerToken() throws Exception {
        return tokenFor("officer", "rahasia-pengujian");
    }

    private String tokenFor(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        LoginRequest.builder().username(username).password(password).build())))
                .andExpect(status().isOk())
                .andReturn();

        return json(result).path("data").path("token").asText();
    }

    private JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private int createCustomer(String token) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/customers")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CustomerRequest.builder()
                        .accountNumber(nextAccountNumber())
                        .customerName("Nasabah Uji")
                        .customerType(CustomerType.BASIC)
                        .build())))
                .andExpect(status().isCreated())
                .andReturn();

        return json(result).path("data").path("customerId").asInt();
    }

    @Test
    @DisplayName("permintaan tanpa token ditolak 401, bukan dilayani")
    void tanpaTokenDitolak() throws Exception {
        mockMvc.perform(get("/api/v1/customers"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/v1/reports/portfolio"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/me/loans"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("token palsu atau rusak ditolak 401")
    void tokenPalsuDitolak() throws Exception {
        mockMvc.perform(get("/api/v1/customers").header("Authorization", "Bearer bukan.token.asli"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("sandi salah dibalas 401 dengan pesan yang tidak membocorkan keberadaan akun")
    void sandiSalahDitolak() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        LoginRequest.builder().username("officer").password("salah").build())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errors").value("Username atau password salah"));

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        LoginRequest.builder().username("tidak-ada").password("salah").build())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errors").value("Username atau password salah"));
    }

    @Test
    @DisplayName("petugas dapat mengelola nasabah, nasabah tidak")
    void pemisahanPeran() throws Exception {
        String officer = officerToken();
        int customerId = createCustomer(officer);

        String username = "nasabah" + customerId;
        mockMvc.perform(post("/api/v1/auth/users")
                .header("Authorization", "Bearer " + officer)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(RegisterUserRequest.builder()
                        .username(username)
                        .password("sandi-nasabah")
                        .role(Role.CUSTOMER)
                        .customerId(customerId)
                        .build())))
                .andExpect(status().isCreated());

        String customer = tokenFor(username, "sandi-nasabah");

        // Nasabah tidak boleh menyentuh daftar seluruh nasabah maupun laporan.
        mockMvc.perform(get("/api/v1/customers").header("Authorization", "Bearer " + customer))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/v1/reports/portfolio").header("Authorization", "Bearer " + customer))
                .andExpect(status().isForbidden());

        // Tetapi boleh membaca datanya sendiri, tanpa menyebut nomor rekening.
        mockMvc.perform(get("/api/v1/me/loans").header("Authorization", "Bearer " + customer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // Dan petugas tetap punya akses penuh.
        mockMvc.perform(get("/api/v1/customers").header("Authorization", "Bearer " + officer))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("identitas nasabah diambil dari token, bukan dari alamat yang bisa ditebak")
    void identitasDariToken() throws Exception {
        String officer = officerToken();
        int milikOrangLain = createCustomer(officer);
        int milikSendiri = createCustomer(officer);

        String username = "nasabah" + milikSendiri;
        mockMvc.perform(post("/api/v1/auth/users")
                .header("Authorization", "Bearer " + officer)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(RegisterUserRequest.builder()
                        .username(username)
                        .password("sandi-nasabah")
                        .role(Role.CUSTOMER)
                        .customerId(milikSendiri)
                        .build())))
                .andExpect(status().isCreated());

        String customer = tokenFor(username, "sandi-nasabah");

        // Jalur lama membiarkan siapa pun menyebut nomor rekening orang lain.
        // Sekarang alamat itu hanya milik petugas, dan nasabah kehabisan cara
        // untuk menunjuk data selain miliknya sendiri.
        mockMvc.perform(get("/api/v1/customers/" + milikOrangLain + "/loans")
                .header("Authorization", "Bearer " + customer))
                .andExpect(status().isForbidden());

        MvcResult me = mockMvc.perform(get("/api/v1/me/loans")
                .header("Authorization", "Bearer " + customer))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(json(me).path("data")).isEmpty();
    }

    @Test
    @DisplayName("masukan tidak valid dibalas 400 beserta nama fieldnya, bukan 500")
    void masukanTidakValid() throws Exception {
        String officer = officerToken();

        mockMvc.perform(post("/api/v1/customers")
                .header("Authorization", "Bearer " + officer)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CustomerRequest.builder()
                        .accountNumber("abc")
                        .customerName("Nasabah Uji")
                        .customerType(CustomerType.BASIC)
                        .build())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").value(org.hamcrest.Matchers.containsString("accountNumber")));

        // Parameter paging negatif dulu menembus menjadi 500.
        mockMvc.perform(get("/api/v1/customers?page=-1").header("Authorization", "Bearer " + officer))
                .andExpect(status().isBadRequest());

        // Enum yang tidak dikenali dibalas dengan daftar pilihan yang sah.
        mockMvc.perform(get("/api/v1/customers?customerType=SUPER").header("Authorization", "Bearer " + officer))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").value(org.hamcrest.Matchers.containsString("BASIC")));
    }

    @Test
    @DisplayName("pencarian tanpa hasil dibalas 200 dengan daftar kosong, bukan 404")
    void pencarianKosong() throws Exception {
        String officer = officerToken();

        mockMvc.perform(get("/api/v1/customers?customerName=tidak-ada-nama-seperti-ini")
                .header("Authorization", "Bearer " + officer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isEmpty())
                .andExpect(jsonPath("$.paging.totalItems").value(0));
    }

    @Test
    @DisplayName("pembayaran bernominal negatif ditolak 400 lewat jalur HTTP")
    void pembayaranNegatifDitolak() throws Exception {
        String officer = officerToken();
        int customerId = createCustomer(officer);

        MvcResult loan = mockMvc.perform(post("/api/v1/loans")
                .header("Authorization", "Bearer " + officer)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(LoanRequest.builder()
                        .customerId(customerId)
                        .amount(new BigDecimal("1000000"))
                        .startDate(LocalDate.now())
                        .tenor("6 bulan")
                        .build())))
                .andExpect(status().isCreated())
                .andReturn();

        int loanId = json(loan).path("data").path("loanId").asInt();

        mockMvc.perform(post("/api/v1/payments")
                .header("Authorization", "Bearer " + officer)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(PaymentRequest.builder()
                        .loanId(loanId)
                        .amount(new BigDecimal("-100000"))
                        .paymentDate(LocalDate.now())
                        .paymentMethod(PaymentMethod.BANK_TRANSFER)
                        .build())))
                .andExpect(status().isBadRequest());

        // Sisa pinjaman harus tetap utuh.
        mockMvc.perform(get("/api/v1/loans/" + loanId).header("Authorization", "Bearer " + officer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.remain").value(1000000.00));
    }
}
