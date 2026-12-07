# Sherlock Face Search (Android - Java)

iOS'taki **Sherlock: AI Face Search** uygulamasının mantığını temel alan Android (Java) projesi.

## Özellikler
- **Kamera & Galeri Desteği:** Fotoğraf çekme (`FileProvider`) veya galeriden görsel seçme.
- **Cihaz İçi Yüz Algılama (ML Kit):** Fotoğraftaki yüzleri otomatik bulur, çerçeve içine alır ve dokunarak istediğin yüzü seçmeni sağlar.
- **Otomatik Yüz Kırpma & EXIF Düzeltme:** Seçilen yüzü uygun kenar payıyla kırpar.
- **Görsel Arama Tarayıcısı:** Google Lens, Yandex Görsel veya Bing Görsel arama sayfalarını uygulama içinde açar ve dosya yükleme istendiğinde kırpılan yüzü otomatik olarak aktarır.
- **Arama Geçmişi:** Son aramaları cihazda yerel olarak saklar.

## APK Oluşturma (2 Yöntem)

### 1. Android Studio ile (Bilgisayarda)
1. Bu klasörü Android Studio'da **Open** diyerek aç.
2. Gradle senkronizasyonunun bitmesini bekle.
3. Üst menüden **Build > Build Bundle(s) / APK(s) > Build APK(s)** yolunu izle.
4. Çıkan `.apk` dosyasını telefonuna atıp kur.

### 2. GitHub Actions ile (Android Studio Kurmadan Bulutta)
1. GitHub'da ücretsiz yeni bir repo oluştur ve bu klasördeki tüm dosyaları (`.github` klasörü dahil) yükle.
2. Repo sayfasında **Actions** sekmesine gir ve **Build Android Debug APK** iş akışını çalıştır.
3. İşlem bitince **Artifacts** altından `SherlockFaceSearch-debug-apk` dosyasını indirip telefonuna kur.
# App-Builder-for-Android
