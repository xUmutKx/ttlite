# TT Lite

<p align="center"><img src="docs/ekran.png" width="320" alt="TT Lite ana sayfa"></p>

Türk Telekom için minimal, AMOLED siyah, Material tarzı Android istemcisi (~50 KB, bağımlılıksız, saf Java).

- SMS kodu ile giriş (gerekirse captcha gösterir)
- Fatura tutarı / bakiye, internet-dakika-SMS kullanımı
- Sil Süpür hakkını ana sayfadan "Kazı"
- Arka planda 3 saatte bir kontrol: %80/%90/%100 kullanım ve yeni Sil Süpür bildirimi
- Accent rengi: beyaz
- Güncel fatura kartı: tutar, kesim tarihi, kalan süre, **otomatik ödeme talimatı (Var/Yok)** ve açılır **fatura detayı** (tarife, ek hizmetler, vergiler...)
- Başlıklarda ikonlar (kullanım, taahhüt, Sil Süpür, TL)

## Derleme
GitHub Actions her `git push` ile derler; APK `apk` dalına `TTLite.apk` olarak yazılır.

```
gh api 'repos/xUmutKx/ttlite/contents/TTLite.apk?ref=apk' --jq .content | base64 -d > TTLite.apk
```

## İmza
Tüm sürümler repodaki `ttlite.jks` ile imzalanır (şifre/alias `app/build.gradle` içinde), böylece APK'lar birbirinin üstüne direkt güncellenir.
Not: v1.0 rastgele CI imzasıyla derlenmişti; v1.1'e geçerken bir kez kaldırıp kurmak gerekir.

## API
Giriş (OIM): `customer/msisdn/otp` -> `sso/msisdn-login`. Veri (MOIM): `dashboard/getpostpaid|getprepaid`, `cbox/getCampaigns`, `cbox/sendFeaturedCampaignActivation`.
MOIM adresi `Api.MOIMS` listesinden sırayla denenir; çalışan adres cihazda saklanır. Hata ekranı HTTP kodu ve denenen adresleri gösterir.
