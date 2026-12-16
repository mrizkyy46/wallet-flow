# WalletFlow

WalletFlow adalah aplikasi backend dompet digital untuk pendaftaran akun, isi saldo, dan transfer antarpengguna. Setiap transfer memperbarui saldo pengirim dan penerima dalam satu transaksi database. Layanan terpisah menerima peristiwa transaksi melalui Kafka untuk mencatat riwayat dan menghitung ringkasan.

**[Instalasi lokal](#instalasi-lokal) · [Demo transfer](#demo-transfer) · [Arsitektur](#arsitektur) · [Pengujian](#pengujian) · [Pemecahan masalah](#pemecahan-masalah)**

## Satu repositori, dua microservice

WalletFlow menggunakan **monorepo** untuk menyimpan kode kedua layanan, konfigurasi Docker, dan dokumentasi dalam satu repositori. Saat dijalankan, setiap layanan merupakan aplikasi Spring Boot tersendiri dengan proses build Maven, container, port, dan migrasi Flyway masing-masing. Docker Compose memudahkan kita menjalankan keduanya sekaligus. Jika hanya satu layanan yang berubah, kita bisa membangun ulang layanan tersebut secara terpisah.

| Aspek | [wallet-service](./wallet-service) | [transaction-service](./transaction-service) |
|---|---|---|
| Tanggung jawab | Memeriksa dan menjalankan transaksi | Mencatat transaksi yang selesai dan menghitung ringkasan |
| Sumber data | Permintaan HTTP dari klien | Pesan Kafka dari outbox layanan dompet |
| Database | `wallet_db` | `transaction_db` |
| Swagger lokal | [API dompet · 8080](http://localhost:8080/swagger-ui/index.html) | [Pemantauan layanan · 8081](http://localhost:8081/swagger-ui/index.html) |

### wallet-service — Pengelolaan dompet

**wallet-service** mengelola saldo terkini, memverifikasi identitas pengguna, menerbitkan JWT, serta memproses isi saldo dan transfer. Saat ada transfer, layanan ini mengunci kedua dompet, memeriksa `Idempotency-Key` untuk mencegah transaksi ganda, lalu memastikan saldo mencukupi. Perubahan saldo, catatan transaksi, dan pesan di tabel outbox disimpan dalam satu transaksi database. Proses latar belakang kemudian mengirim pesan tersebut ke Kafka.

### transaction-service — Riwayat dan ringkasan transaksi

**transaction-service** mencatat transaksi yang sudah selesai ke buku besar (ledger). Sebelum mencatat, layanan memeriksa ID pesan untuk mencegah pencatatan ganda. Secara paralel, Kafka Streams mengelompokkan transaksi berdasarkan jenis dan interval satu menit. Proses lain membaca hasil agregasi dari Kafka dan menyimpannya di `transaction_db`.

> **Saat mencoba transfer**
> Saldo baru langsung terlihat melalui API dompet setelah transfer berhasil. Riwayat dan ringkasan bisa muncul beberapa detik kemudian karena pemrosesannya berlangsung secara asinkron. Untuk memeriksa hasilnya, jalankan kueri di `transaction_db` tanpa mengirim ulang transfer.

## Arsitektur

```mermaid
flowchart TD
    C[Klien] -->|HTTP| W[Layanan dompet]
    W -->|Saldo dan outbox| D[(wallet_db)]
    W -->|Pencabutan token| R[(Redis)]
    D -->|Pesan tertunda| P[Pengirim pesan outbox]
    P --> K[Kafka · transaksi selesai]
    K --> L[Pencatat buku besar]
    K --> S[Kafka Streams]
    S --> Q[Kafka · ringkasan]
    Q --> A[Penyimpan ringkasan]
    L --> T[(transaction_db)]
    A --> T
    subgraph Wallet [wallet-service]
        W
        P
    end
    subgraph History [transaction-service]
        L
        S
        A
    end
```

Saat dijalankan secara lokal, kedua database berada di satu instans PostgreSQL 19. Tiap layanan mengelola tabelnya sendiri dan bertukar ID dompet serta ID transaksi melalui pesan Kafka.

| Topik Kafka | Isi pesan |
|---|---|
| `wallet.transaction.completed` | Detail satu transaksi yang telah selesai untuk pencatatan di buku besar dan pengolahan oleh Kafka Streams |
| `wallet.transaction.summary` | Jumlah transaksi dan total nominal terbaru per jenis transaksi untuk setiap interval waktu |

Alamat bawaan Kafka adalah `kafka:29092` di jaringan Docker Compose dan `localhost:9092` dari komputer lokal.

<details>
<summary><strong>Lihat diagram relasi tabel (ERD)</strong></summary>

```mermaid
erDiagram
    USERS ||--o| WALLETS : memiliki
    WALLETS ||--o{ TRANSACTIONS : memulai
    WALLETS o|--o{ TRANSACTIONS : menerima
    TRANSACTIONS ||--o{ OUTBOX_EVENTS : menghasilkan
    PROCESSED_EVENTS ||--o{ TRANSACTION_ENTRIES : mencatat
    TRANSACTION_SUMMARIES {
        timestamp window_start
        timestamp window_end
        string transaction_type
        bigint total_transactions
        decimal total_amount
    }
```

Empat tabel pertama berada di `wallet_db`, sedangkan tiga tabel lainnya berada di `transaction_db`. Kombinasi waktu awal interval dan jenis transaksi menentukan identitas unik setiap ringkasan.

</details>

## Instalasi lokal

Buka petunjuk sesuai sistem operasi pada setiap langkah. Setelah menyalin repositori, jalankan semua perintah dari direktori utama `wallet-flow`.

| Sistem operasi | Shell | Lingkungan Docker |
|---|---|---|
| Linux | Bash atau Zsh | Docker Engine dengan Compose v2 |
| macOS | Zsh atau Bash | Docker Desktop dengan container Linux |
| Windows | PowerShell | Docker Desktop dengan container Linux |

Siapkan Git dan OpenSSL. Docker menyediakan Java dan Maven saat membangun image. Instal JDK 21 di komputer jika ingin menjalankan [pengujian Maven](#pengujian) secara lokal.

### 1. Salin repositori dan atur konfigurasi

<details>
<summary><strong>Linux dan macOS</strong></summary>

```bash
git clone https://github.com/mrizkyy46/wallet-flow.git
cd wallet-flow
[ -e .env ] || cp .env.example .env
```

</details>

<details>
<summary><strong>Windows</strong></summary>

```powershell
git clone https://github.com/mrizkyy46/wallet-flow.git
Set-Location wallet-flow
if (!(Test-Path .env)) { Copy-Item .env.example .env }
```

</details>

Di file `.env`, sesuaikan `POSTGRES_USER`, `POSTGRES_PASSWORD`, dan `REDIS_PASSWORD`. Pertahankan nama database `wallet_db` dan `transaction_db`. Docker Compose mengatur alamat layanan di jaringan internal. Jika memakai volume PostgreSQL lama, gunakan kredensial semula. Skrip inisialisasi hanya berjalan saat volume masih kosong.

### 2. Siapkan pasangan kunci JWT

Buat pasangan kunci untuk instalasi baru. Jika sudah ada, gunakan kembali pasangan tersebut. Jika salah satu file hilang, pulihkan pasangan kunci sebelum melanjutkan.

<details>
<summary><strong>Linux dan macOS</strong></summary>

```bash
(
  set -e
  umask 077
  mkdir -p keys
  if [ ! -e keys/private.pem ] && [ ! -e keys/public.pem ]; then
    openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out keys/private.pem
    openssl pkey -in keys/private.pem -pubout -out keys/public.pem
    chmod 644 keys/public.pem
  fi
  if [ ! -s keys/private.pem ] || [ ! -s keys/public.pem ]; then
    echo "Pulihkan kunci JWT sebelum menjalankan Compose." >&2
    exit 1
  fi
)
```

</details>

<details>
<summary><strong>Windows</strong></summary>

```powershell
New-Item -ItemType Directory -Force keys | Out-Null
if (!(Test-Path keys/private.pem) -and !(Test-Path keys/public.pem)) {
    openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out keys/private.pem
    if ($LASTEXITCODE -ne 0) { throw "Gagal membuat kunci" }
    openssl pkey -in keys/private.pem -pubout -out keys/public.pem
    if ($LASTEXITCODE -ne 0) { throw "Gagal mengekspor kunci publik" }
}
if (!(Test-Path keys/private.pem -PathType Leaf) -or !(Test-Path keys/public.pem -PathType Leaf)) {
    throw "File kunci JWT tidak ditemukan"
}
```

</details>

### 3. Bangun image dan jalankan layanan

<details>
<summary><strong>Linux dan macOS</strong></summary>

```bash
docker compose config --quiet && docker compose build
```

Periksa apakah pengguna yang menjalankan aplikasi di dalam container dapat membaca file kunci. Jika salah satu pemeriksaan gagal, lihat [pemecahan masalah](#pemecahan-masalah) sebelum menjalankan layanan.

```bash
docker compose run --rm --no-deps --entrypoint sh wallet-service -c 'test -r /keys/private.pem && test -r /keys/public.pem' && echo "Kunci wallet-service dapat dibaca"
docker compose run --rm --no-deps --entrypoint sh transaction-service -c 'test -r /keys/public.pem' && echo "Kunci transaction-service dapat dibaca"
```

Setelah kedua pemeriksaan berhasil, jalankan semua container.

```bash
docker compose up -d
docker compose ps -a
```

</details>

<details>
<summary><strong>Windows</strong></summary>

```powershell
docker compose config --quiet
if ($LASTEXITCODE -ne 0) { throw "Periksa konfigurasi Compose" }
docker compose up -d --build
docker compose ps -a
```

</details>

### 4. Periksa status layanan

Tunggu hingga kedua aplikasi Spring Boot selesai dijalankan. Pastikan kedua endpoint mengembalikan status **UP**.

<details>
<summary><strong>Linux dan macOS</strong></summary>

```bash
curl -fsS http://localhost:8080/actuator/health
curl -fsS http://localhost:8081/actuator/health
```

</details>

<details>
<summary><strong>Windows</strong></summary>

```powershell
Invoke-RestMethod http://localhost:8080/actuator/health
Invoke-RestMethod http://localhost:8081/actuator/health
```

</details>

## Demo transfer

Buka [Swagger UI untuk wallet-service](http://localhost:8080/swagger-ui/index.html). Gunakan dua akun baru agar saldo awal masing-masing nol.

### 1. Daftarkan pengirim dan penerima

Daftarkan dua akun dengan alamat email berbeda melalui `POST /api/v1/auth/register`. Simpan `data.walletId` milik penerima. Masuk sebagai pengirim melalui `POST /api/v1/auth/login`. Tempel nilai `data.accessToken` ke kolom **Authorize** tanpa awalan `Bearer`.

### 2. Isi saldo pengirim

Panggil `POST /api/v1/wallets/top-up` dengan `Idempotency-Key` baru. Untuk membuat nilai unik, jalankan `openssl rand -hex 16` di Linux atau macOS, atau `[guid]::NewGuid().ToString()` di PowerShell.

```json
{
  "amount": 100000,
  "description": "Demo isi saldo"
}
```

### 3. Kirim dana

Panggil `POST /api/v1/wallets/transfer` dengan **kunci baru**. Ganti nilai `destinationWalletId` dengan UUID dompet penerima. Simpan kunci ini untuk menguji permintaan berulang.

```json
{
  "destinationWalletId": "<uuid-dompet-penerima>",
  "amount": 30000,
  "description": "Demo transfer"
}
```

### 4. Periksa hasil transfer

| Skenario | Hasil yang diharapkan |
|---|---|
| Ulangi transfer dengan data dan kunci yang sama | ID transaksi tetap sama dan saldo hanya terpotong sekali |
| Ubah nominal dengan kunci yang sama | HTTP 409 |
| Kirim 80.000 dengan kunci baru | HTTP 422 karena saldo tidak cukup |
| Panggil `GET /api/v1/wallets/me/balance` dengan token masing-masing pengguna | Pengirim **70.000** · Penerima **30.000** |
| Panggil `POST /api/v1/auth/logout`, lalu akses `GET /api/v1/auth/me` dengan token yang sudah dicabut | HTTP 401 |

### 5. Periksa ringkasan transaksi

Jalankan kueri berikut di `transaction_db` setelah demo. Ringkasan bisa mencakup transaksi lain pada menit yang sama. Jika demo melewati pergantian menit, hasilnya dapat terbagi ke beberapa baris.

```sql
SELECT window_start, window_end, transaction_type,
       total_transactions, total_amount
FROM transaction_summaries
ORDER BY window_start DESC, transaction_type
LIMIT 10;
```

## Panduan implementasi

| Topik | Bagian kode yang dapat ditinjau |
|---|---|
| Spring IoC dan Java Stream | Spring menyuntikkan daftar strategi ke `TransactionService`. Java Stream mengubahnya menjadi `Map` yang tidak dapat diubah, dengan jenis transaksi sebagai kunci. |
| Transaksi bersamaan | `WalletRepository` mengunci dompet berdasarkan urutan ID. `TransactionService` memeriksa kunci idempotensi dalam transaksi database yang sama. |
| SQL native PostgreSQL | `OutboxRepository` menggunakan `FOR UPDATE SKIP LOCKED`. `ProcessedEventRepository` mencegah duplikasi dengan `ON CONFLICT`. `TransactionSummaryRepository` memperbarui ringkasan hanya jika jumlah transaksi bertambah. |
| Kafka Streams | `TransactionStream` menghitung ringkasan per jenis transaksi setiap interval satu menit dengan toleransi keterlambatan data 24 jam. |
| Redis dan JWT | `TokenBlacklistService` menyimpan informasi pencabutan token di Redis hingga 60 detik setelah token kedaluwarsa. Layanan membaca saldo dari PostgreSQL. |
| Docker | Kedua layanan menggunakan satu `Dockerfile` dengan Maven pada tahap build dan pengguna non-root saat menjalankan Java. Hanya `wallet-service` yang memiliki akses ke kunci privat. |

## Pengujian

Proses build Docker melewati pengujian. Gunakan lingkungan lokal khusus demo. Sebelum menjalankan tes, hubungkan aplikasi klien SQL ke database `postgres` menggunakan akun pemilik database, lalu buat `wallet_test_db` satu kali.

```sql
CREATE DATABASE wallet_test_db;
```

Dari direktori utama repositori, jalankan tes layanan dompet dan tes topologi Kafka Streams. Tes integrasi dompet menyimpan data uji dan menggunakan objek tiruan untuk `OutboxService`. Tes topologi berjalan tanpa broker Kafka aktif. Untuk memeriksa pengiriman pesan secara langsung, gunakan demo Swagger dan kueri ringkasan di atas.

**Linux dan macOS**

Jalankan Maven Wrapper melalui `sh` agar skrip tetap berjalan meskipun belum memiliki izin eksekusi.

```bash
(cd wallet-service && sh ./mvnw clean test -Dspring.profiles.active=test)
(cd transaction-service && sh ./mvnw -Dtest=TransactionStreamTest test)
```

**Windows**

```powershell
Push-Location wallet-service
try {
    .\mvnw.cmd clean test "-Dspring.profiles.active=test"
    if ($LASTEXITCODE -ne 0) { throw "Pengujian dompet gagal" }
} finally { Pop-Location }
Push-Location transaction-service
try {
    .\mvnw.cmd "-Dtest=TransactionStreamTest" test
    if ($LASTEXITCODE -ne 0) { throw "Pengujian topologi gagal" }
} finally { Pop-Location }
```

## Pemecahan masalah

**Izin baca kunci JWT di Linux.** Jika Docker Engine berjalan sebagai root tanpa pemetaan ulang namespace pengguna, periksa UID pengguna di dalam image. Jika berbeda dari UID lokal, gunakan ACL Linux untuk memberikan izin baca kunci privat kepada UID tersebut. Jangan memasukkan kunci privat ke Git atau memberikan izin baca kepada semua pengguna.

```bash
app_uid=$(docker compose run --rm -T --no-deps --entrypoint id wallet-service -u) &&
  setfacl -m "u:${app_uid}:r" keys/private.pem
```

Ulangi kedua pemeriksaan kunci. Jika menggunakan Docker rootless atau pemetaan ulang namespace pengguna, periksa pemetaan UID ke host sebelum mengubah izin. Di macOS, pastikan Docker Desktop dapat mengakses direktori repositori dan kedua file kunci merupakan file biasa.

**Kendala umum**

- Jika layanan terus memulai ulang, periksa `docker compose logs --tail=150 wallet-service transaction-service`. Periksa `.env` dan kedua file PEM sebelum membangun ulang image.
- Jika port 8080 atau 8081 sedang digunakan, hentikan aplikasi yang berjalan dari IDE.
- Jika Swagger gagal dibuka, periksa `/v3/api-docs` pada port yang sama dan pastikan image sudah dibangun ulang setelah perubahan dependensi.
- Untuk menghentikan demo tanpa menghapus volume data, jalankan `docker compose down`. Jangan masukkan `.env` atau kunci privat ke Git.

Demo lokal ini menggunakan HTTP dan satu broker Kafka. Gunakan data fiktif selama pengujian.
