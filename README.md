# Sinefil – Mobil Film ve DVD Satış Uygulaması

## Proje Hakkında

Sinefil, Mobil Uygulama Geliştirme dersi kapsamında Kotlin programlama dili kullanılarak Android Studio ortamında geliştirilmiş bir mobil film ve DVD satış uygulamasıdır.

## Kullanılan Teknolojiler

- Kotlin
- XML
- Firebase Authentication
- Cloud Firestore
- Retrofit
- Gson
- Glide
- TMDB API
- GNews API

## Kullanıcı Özellikleri

- Kayıt olma, giriş yapma ve şifre sıfırlama
- Film listeleme, arama ve inceleme
- Sepete ürün ekleme ve çıkarma
- Sipariş oluşturma ve sipariş takibi
- Profil bilgilerini güncelleme
- Hesap pasifleştirme
- Güncel filmleri keşfetme
- Sinema haberlerini görüntüleme

## Yönetici Özellikleri

- Film ekleme, düzenleme ve silme
- Film stok ve yayın durumu yönetimi
- Kullanıcı listeleme ve düzenleme
- Kullanıcı pasifleştirme, aktifleştirme ve silme
- Sipariş listeleme ve durum güncelleme
- Yönetici profilini düzenleme

## Projenin Çalıştırılması

1. Projeyi GitHub üzerinden indirin.
2. Android Studio ile proje klasörünü açın.
3. Gradle senkronizasyonunu tamamlayın.
4. Firebase projesi oluşturun ve Authentication ile Cloud Firestore servislerini etkinleştirin.
5. Firebase yapılandırma dosyasını (`google-services.json`) app klasörüne ekleyin.
6. TMDB ve GNews API anahtarlarını temin edin.
7. local.properties dosyasına TMDB_ACCESS_TOKEN ve GNEWS_API_KEY değerlerini ekleyin.
8. Firebase güvenlik kurallarını ve indekslerini yapılandırın.
9. Uygulamayı Android emülatörü veya fiziksel Android cihaz üzerinde çalıştırın.

Güvenlik nedeniyle kişisel API anahtarları ve yerel yapılandırma dosyaları GitHub deposuna eklenmemiştir.

## Firebase Yedeği

firebase klasöründe aşağıdaki dosyalar bulunmaktadır:

- sinefil_firestore_demo.json: Anonimleştirilmiş veritabanı yedeği
- firestore.rules: Firestore güvenlik kuralları
- firestore.indexes.json: Firestore indeksleri

JSON yedeği özel dışa aktarım biçimindedir. Firebase Authentication hesaplarını içermez ve doğrudan Firestore içe aktarma dosyası değildir.

## Geliştirici

Mustafa Berke Eker

Kocaeli Üniversitesi – Teknoloji Fakültesi

Bilişim Sistemleri Mühendisliği

## Projenin Amacı

Bu uygulama eğitim amacıyla geliştirilmiş bir üniversite projesidir. Gerçek ödeme işlemleri gerçekleştirilmemektedir.
