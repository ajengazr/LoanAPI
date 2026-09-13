# LoanAPI

API pengelolaan nasabah, pinjaman, dan pembayaran. Spring Boot 3.4.2, Java 21, MySQL.

---

## ⚠️ Basis data lama harus dibuat ulang

Skema berubah cukup dalam — nilai uang pindah dari `INT` ke `DECIMAL(19,2)`, ada
tabel `app_user`, dan `loan` mendapat kolom `version`. Skema kini dikelola Flyway
dengan `spring.jpa.hibernate.ddl-auto=validate`, jadi basis data lama yang dibuat
`ddl-auto=update` tidak akan lolos.

Sebelum menjalankan pertama kali:

```bash
mysql -u root -e "DROP DATABASE IF EXISTS db_pub_loan; CREATE DATABASE db_pub_loan;"
```

Flyway akan membangun seluruh tabel dari `src/main/resources/db/migration/V1__baseline_schema.sql`.

---

## Menjalankan

```bash
./mvnw spring-boot:run
```

Profil bawaannya `dev`, jadi bisa langsung jalan tanpa konfigurasi tambahan.
Swagger UI terbuka di <http://localhost:8085>.

Saat start pertama, satu akun petugas dibuat otomatis karena tabel akun masih
kosong. **Sandinya acak dan hanya dicetak sekali ke log** — cari blok ini:

```
====================================================================
Akun petugas pertama dibuat: username 'officer'
Password sementara: xxxxxxxxxxxxxxxxxxxxxxxx
====================================================================
```

Ingin menentukan sandinya sendiri:

```bash
APP_BOOTSTRAP_OFFICER_PASSWORD=sandi-pilihan-anda ./mvnw spring-boot:run
```

---

## Masuk ke API

Seluruh endpoint menuntut token kecuali `POST /api/v1/auth/login`.

```bash
curl -X POST http://localhost:8085/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"officer","password":"SANDI_DARI_LOG"}'
```

Balasannya memuat `data.token`. Kirimkan di setiap permintaan berikutnya:

```bash
curl http://localhost:8085/api/v1/customers \
  -H "Authorization: Bearer TOKEN_ANDA"
```

Di Swagger UI, tekan tombol **Authorize** lalu tempelkan tokennya.

---

## Dua peran

| Peran | Kewenangan |
|---|---|
| `OFFICER` | Seluruh CRUD nasabah, pinjaman, pembayaran, dan laporan portofolio |
| `CUSTOMER` | Hanya `GET /api/v1/me/loans` — membaca riwayatnya sendiri |

Akun nasabah dibuat petugas, bukan lewat pendaftaran mandiri:

```bash
curl -X POST http://localhost:8085/api/v1/auth/users \
  -H "Authorization: Bearer TOKEN_PETUGAS" \
  -H "Content-Type: application/json" \
  -d '{"username":"budi","password":"sandi-budi","role":"CUSTOMER","customerId":1}'
```

`GET /api/v1/me/loans` tidak menerima parameter apa pun. Identitas nasabah
diambil dari klaim token, sehingga tidak ada cara bagi klien untuk menunjuk data
nasabah lain.

---

## Peta endpoint

Seluruh alamat pindah ke `/api/v1`.

| Lama | Baru |
|---|---|
| — | `POST /api/v1/auth/login` |
| — | `POST /api/v1/auth/users` |
| — | `GET /api/v1/auth/me` |
| `POST /customers` | `POST /api/v1/customers` |
| `GET /customers/find-all-with-filter` | `GET /api/v1/customers` |
| `PUT /customers/{id}` | `PUT /api/v1/customers/{id}` |
| `DELETE /customers/delete/{id}` | `DELETE /api/v1/customers/{id}` |
| `POST /loan` | `POST /api/v1/loans` |
| `GET /loan/search` | `GET /api/v1/loans` |
| `PUT loam/update/{id}` *(salah ketik)* | `PUT /api/v1/loans/{id}` |
| `DELETE loan/delete/{id}` | `DELETE /api/v1/loans/{id}` |
| `GET /loan-active` | `GET /api/v1/loans?status=ACTIVE` |
| `GET /loan-report` | `GET /api/v1/reports/portfolio` |
| `GET /loan-report-by-customer-type/{type}` | `GET /api/v1/reports/portfolio?customerType={type}` |
| `GET /personal-loan-history/{accountNumber}` | `GET /api/v1/me/loans` *(nasabah)*<br>`GET /api/v1/customers/{id}/loans` *(petugas)* |
| `POST /payment` | `POST /api/v1/payments` |
| `PUT /payment/update/{id}` | `PUT /api/v1/payments/{id}` |
| `DELETE /payment/delete/{id}` | `DELETE /api/v1/payments/{id}` |
| `GET /payment/search` | `GET /api/v1/payments` |

### Nilai berhingga kini enum

Ditulis huruf besar, tetapi bentuk longgar tetap diterima (`"bank transfer"`,
`"Bank-Transfer"`, dan `"BANK_TRANSFER"` sama saja).

- `customerType` — `BASIC`, `PRIORITY`
- `status` — `ACTIVE`, `OVERDUE`, `COMPLETED` (selalu dihitung sistem, tidak pernah dikirim klien)
- `paymentMethod` — `CREDIT_CARD`, `BANK_TRANSFER`, `E_WALLET`

---

## Menjalankan di server

Profil `prod` tidak memuat kunci token bawaan, jadi keduanya wajib disetel:

```bash
export SPRING_PROFILES_ACTIVE=prod
export APP_JWT_SECRET="string-acak-minimal-32-karakter"
export DB_URL="jdbc:mysql://host:3306/db_pub_loan"
export DB_USERNAME=loanapi
export DB_PASSWORD=...
java -jar target/uts-0.0.1-SNAPSHOT.jar
```

Aplikasi menolak start bila `APP_JWT_SECRET` kosong atau kurang dari 32 byte —
lebih baik berhenti di awal daripada berjalan dengan token yang bisa dipalsu.
Pada profil `prod`, Swagger UI ikut tertutup.

---

## Pengujian

```bash
./mvnw clean verify
```

58 pengujian, tanpa perlu MySQL — basisnya H2 dalam memori.

| Berkas | Yang dijaga |
|---|---|
| `SecurityFlowTest` | Penolakan tanpa token, token palsu, dan pemisahan peran, lewat HTTP sungguhan |
| `PaymentServiceTest` | Aritmetika pembayaran: nominal negatif, pelunasan tepat, koreksi naik dan turun, pembatalan |
| `LoanServiceTest` | Penurunan ulang sisa pinjaman dan penjagaan agar tidak pernah negatif |
| `CustomerServiceTest` | Keunikan nomor rekening dan kebijakan penghapusan |
| `LoanRepositoryTest` | Setiap kueri JPQL buatan tangan dijalankan sungguhan |
| `MigrationSchemaTest` | Migrasi Flyway divalidasi Hibernate kolom demi kolom |
| `TenorCalculatorTest` | Penguraian tenor, termasuk bentuk cacat yang dulu menembus menjadi 500 |
