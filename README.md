# cilginIkili

`cilginIkili`, Bol.com Retailer API uzerinden kategori bazli urun verisi toplayip PostgreSQL'e kaydeden ve basit bir skor ile shortlist ureten Spring Boot uygulamasidir.

## Ozellikler

- Kategori bazli urun ingest (`/api/v1/ingest/{categoryCode}`)
- Son 12 saat icinde ayni EAN tekrarini engelleme
- PostgreSQL uzerinde `product_snapshots` tablosunda saklama
- Basit skor ile shortlist uretme (`/api/v1/shortlist/{categoryCode}`)
- Bol token ve order baglantisi icin test endpointleri

## Teknolojiler

- Java 17
- Spring Boot 4
- Spring Web + WebClient (WebFlux)
- Spring Data JPA
- PostgreSQL
- Maven
- Docker Compose (lokal Postgres icin)

## Gereksinimler

- JDK 17+
- Maven 3.9+
- Docker (opsiyonel ama tavsiye edilir)

## Konfigurasyon

Varsayilan konfigurasyon `src/main/resources/application.yaml` dosyasindadir.

Ozellikle su alanlari kendi ortaminda guncelle:

- `spring.datasource.url`
- `spring.datasource.username`
- `spring.datasource.password`
- `bol.auth.client-id`
- `bol.auth.client-secret`
- `bol.auth.token-url`
- `bol.api.base-url`

Not: Mevcut `application.yaml` icinde Bol credential bilgileri bulunuyor. Gercek kullanimda bunlari environment variable veya secret manager ile yonetmek daha dogrudur.

## Hizli Baslangic

1. PostgreSQL'i ayaga kaldir:

```bash
docker compose up -d
```

2. Uygulamayi calistir:

```bash
mvn spring-boot:run
```

3. Endpointleri test et:

```bash
# Token testi
curl http://localhost:8080/api/v1/test-token

# Orders testi
curl http://localhost:8080/api/v1/test-orders

# Veri cekme (ingest)
curl -X POST "http://localhost:8080/api/v1/ingest/kabelclips?fetchLimit=200"

# Shortlist
curl "http://localhost:8080/api/v1/shortlist/kabelclips?limit=10"
```

## Desteklenen Kategori Kodlari (ornek)

Kod icindeki map'e gore:

- `kabel_organisers`
- `kabelclips`
- `kabelboxen`
- `kabel_management_mix`

Farkli bir deger gonderirsen, API `searchTerm` olarak dogrudan o degeri kullanir.

## Proje Yapisi (kisa)

- `src/main/java/org/cilginIkili/web`: REST controller'lar
- `src/main/java/org/cilginIkili/service`: ingest ve shortlist is mantigi
- `src/main/java/org/cilginIkili/integration`: Bol API client'lari
- `src/main/java/org/cilginIkili/repo`: JPA repository
- `src/main/java/org/cilginIkili/domain`: entity modelleri
