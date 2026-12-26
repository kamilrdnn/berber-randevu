# Berber Randevu

Berber dükkanı için çevrimdışı çalışan Android randevu defteri: takvim, müşteriler, WhatsApp hatırlatma, kasa, yedek.

- Arayüz: `app/src/main/assets/`
- `main` dalına her gönderimde GitHub Actions imzalı APK derler, Releases'a koyar ve `update.json` dosyasını yazar. Uygulama bu dosyaya bakıp güncellemeyi önerir.
- Gerekli secret'lar: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`. İmza anahtarı kaybolursa mevcut kurulumlar güncellenemez.
