# Ada

Kamera çentiğinde duran siyah bir dinamik ada. Dokununca aşağı açılır ve üç eylemi gösterir: **Nerede?**, **Ekranı oku**, **Ayarlar**. Uygulama cihazda çalışır; internet izni istemez.

Bu depo 1., 2. ve 3. aşamayı içerir. **Ekranı oku** ve **Nerede?** çalışır; **Ayarlar** şimdilik yalnızca bir Toast gösterir.

## Gereksinimler

- JDK 17
- Android SDK 35 (`platforms;android-35`, `build-tools;35.0.0`)
- `ANDROID_HOME` ortam değişkeni SDK'ya ayarlı olmalı
- Android 11 (API 30) veya üzeri bir cihaz

## Derleme ve kurulum

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Kullanım

1. Ada uygulamasını aç.
2. **Erişilebilirlik ayarını aç** düğmesine bas.
3. Ayarlar'da **Ada adası**nı bulup aç.
4. Uygulamaya dön. Ada ekranın üstünde görünür.
5. X, Y, genişlik, yükseklik ve köşe kaydırıcılarını değiştir. Ada ve önizleme anında güncellenir.
6. **Kaydet** ayarları saklar. **Sıfırla** kayıtlı ayarları siler ve çentiğe göre varsayılan konuma döner.
7. Adaya dokununca panel aşağı açılır. Panelin dışına dokununca ada geri çekilir.
8. **Ekranı oku**'ya dokun. Panel adaya geri çekilir. Ada ekrandaki görünür metni yukarıdan aşağı Türkçe okur. Okurken adada **Durdur** yazır; dokununca okuma durur.
9. **Nerede?**'ye dokun. Panelde metin kutusu açılır ve klavye görünür. Ekranda bulunmasını istediğin yazıyı veya açıklamayı yazıp **Ara**'ya bas. Tek sonuç varsa öğe daireyle işaretlenir ve kartta **Tamam** çıkar. Birden fazla sonuç varsa listeden birini seç. **Tamam**'a dokununca daire ve kart adaya çekilir.

Ayarlar ekranından kaydetmeden çıkarsan taslak ve adadaki canlı önizleme kayıtlı hale geri döner.

## 1. aşama kapsamı

- Erişilebilirlik izni yönlendirme ekranı
- `DisplayCutout` üst çentiğinden ilk konum tahmini
- Canlı önizlemeli X, Y, genişlik, yükseklik ve köşe ayarı
- Kaydetme ve sıfırlama
- Yay fiziğiyle büyüyen ada ve aşağı kayan panel
- Dışarıya dokununca adaya geri çekilme
- Toast gösteren üç eylem

## 2. aşama kapsamı

- **Ekranı oku:** Panel adaya geri çekilir, sonra erişilebilirlik ağacındaki görünür metinler yukarıdan aşağı toplanır. Şifre alanları atlanır.
- **Türkçe okuma:** Android TextToSpeech kullanılır. Yalnızca cihazda kurulu, internet gerektirmeyen Türkçe ses kabul edilir. Böyle bir ses yoksa kullanıcıya Toast ile uyarı gösterilir ve okuma başlamaz.
- **Durdur:** Okurken ada "Durdur" düğmesi olur. Dokununca okuma durur ve metin okuma motoru kapatılır.
- **Metin yoksa:** "Ekranda okunacak metin bulunamadı." mesajı gösterilir.
- **Gizlilik:** Okunan metin kaydedilmez ve loglanmaz. Ekran görüntüsü alınmaz; OCR veya model yoktur.

## 3. aşama kapsamı

- **Nerede?:** Panelde metin kutusu açılır; pencere odaklanabilir olur ve klavye açılabilir.
- **Arama:** Erişilebilirlik ağacındaki görünür yazı ve içerik açıklamaları Türkçe büyük/küçük harf kuralıyla aranır (I/ı, İ/i). Model, OCR ve ses kullanılmaz.
- **İşaretleme:** Bulunan öğe el çizimi mavi bir daireyle işaretlenir. **Tamam** ile daire ve kart adaya çekilir.
- **Çoklu sonuç:** Birden fazla eşleşme varsa kartta seçim listesi çıkar. Eşleşme yoksa **Bulamadım.** yazısı gösterilir.
- **Ekran değişimi:** Seçim veya işaret görünürken ekran kayar ya da başka ekrana geçilirse işaret temizlenir ve kart adaya çekilir. Kendi penceremiz ve klavye olayları yok sayılır.
- **Gizlilik:** Aranan yazı ve bulunan öğeler kaydedilmez ve loglanmaz.

## Test adımları

1. Uygulamayı derle, cihaza kur ve erişilebilirlik servisini aç.
2. Metin olan bir ekran aç (örneğin Ayarlar veya bir not). Adaya dokunup **Ekranı oku**'ya bas.
3. Panelin adaya geri çekildiğini, adada **Durdur** yazdığını ve metnin Türkçe okunduğunu doğrula.
4. Okurken adaya dokun. Okumanın durduğunu ve adanın eski haline döndüğünü doğrula.
5. Şifre alanı olan bir ekran aç (örneğin giriş ekranı). **Ekranı oku**'nun şifre metnini okumadığını doğrula.
6. Metin olmayan boş bir ekranda **Ekranı oku**'ya bas. "Ekranda okunacak metin bulunamadı." mesajını doğrula.
7. Cihazda internet gerektirmeyen Türkçe ses yoksa uyarı mesajını doğrula. Cihaz ayarlarından Türkçe metin okuma sesini indirip tekrar dene.
8. **Ayarlar** hâlâ yalnızca Toast gösteriyor mu kontrol et.

### 3. aşama test adımları

1. Uygulamayı derle, cihaza kur ve erişilebilirlik servisini aç.
2. Metin olan bir ekran aç (örneğin Ayarlar). Adaya dokunup **Nerede?**'ye bas. Metin kutusunun açıldığını ve klavyenin göründüğünü doğrula.
3. Ekranda olan bir sözcüğü yaz ve **Ara**'ya bas (klavyedeki ara tuşu da çalışmalı). Hedefin mavi, el çizimi bir daireyle işaretlendiğini ve kartta **Tamam** çıktığını doğrula.
4. **Tamam**'a bas. Dairenin ve kartın adaya çekildiğini, pencerenin ada boyuna küçüldüğünü doğrula.
5. Türkçe harf testi: bir not uygulamasına `IŞIK` ve `İSTANBUL` yaz. `ışık` ve `istanbul` aramalarında doğru öğenin bulunduğunu doğrula.
6. Aynı sözcüğün birkaç kez geçtiği bir ekranda ara (örneğin `Ayarlar`). Seçim listesinin çıktığını, birine basınca yalnızca o öğenin işaretlendiğini doğrula.
7. Ekranda olmayan bir sözcük ara (örneğin `zzzz`). **Bulamadım.** yazısını doğrula.
8. Bir öğeyi işaretledikten sonra ekranı kaydır veya başka bir ekrana geç. İşaretin ve kartın temizlendiğini doğrula.
9. Metin kutusunda **Vazgeç**'e bas. Klavyenin kapanıp panelin adaya çekildiğini doğrula.
10. **Ekranı oku**'nun çalışmaya devam ettiğini ve **Ayarlar**'ın hâlâ Toast gösterdiğini doğrula.

## Mimari

- **Overlay:** `IslandAccessibilityService` + `TYPE_ACCESSIBILITY_OVERLAY`. Ayrı kayan pencere izni gerekmez.
- **Pencere kuralı:** Kapalıyken pencere yalnızca ada kadardır. Açılırken bir kez tam ekran olur; animasyon pencerenin içinde oynar. Kapanınca animasyon bittikten sonra yeniden ada boyutuna küçülür.
- **Ekran görüntüsü:** `ScreenCapture` arayüzü `AccessibilityScreenCapture` ile uygulanır; `AccessibilityService.takeScreenshot()` kullanır. Görüntü yalnızca bellekte tutulur, diske yazılmaz. `capture` bloğu bitince bitmap geri dönüştürülür. Eski sürümlerden kalan `noBackupFilesDir/captures` klasörü uygulama açılışında silinir. Serviste `screenCapture` özelliği olarak durur, henüz eylemlere bağlı değildir.
- **Ekran okuma:** `read/ScreenTextCollector.kt` görünür metinleri erişilebilirlik ağacından toplar. `read/ScreenReader.kt` TextToSpeech ile yalnızca cihazdaki çevrimdışı Türkçe sesle okur; iş bitince motoru kapatır. Okunan metin saklanmaz ve loglanmaz.
- **Hedef bulma:** `target/TargetFinder.kt` arayüzü ve `target/TreeTargetFinder.kt` uygulaması. Yalnızca erişilebilirlik ağacındaki görünür yazı ve içerik açıklamaları kullanılır. Türkçe küçük harfe çevirme (`tr-TR`) I/ı ve İ/i eşleşmesini sağlar. Model ve OCR yoktur.
- **Nerede? akışı:** `overlay/LocateUiState.kt` adımları tutar: metin kutusu, seçim listesi ve işaretli öğe. Klavye için tam ekran pencere yalnızca metin kutusu açıkken odaklanabilir olur. İşaret, hedef dikdörtgeninin çevresine iki ince mavi el çizimi çizgiyle çizilir; kapanırken adaya doğru büyüklüğü küçülür ve adanın merkezine kayar.
- **Tema:** Yalnızca düz siyah, gri, mavi ve koyu mavi. Gradyen, saydamlık geçişi veya fade yok. Geçişler yay fiziği, kayma ve adadan büyüme ile yapılır.

## Önemli dosyalar

- `app/src/main/AndroidManifest.xml`
- `app/src/main/res/xml/accessibility_service_config.xml`
- `app/src/main/java/com/island/app/overlay/IslandAccessibilityService.kt`
- `app/src/main/java/com/island/app/overlay/IslandOverlay.kt`
- `app/src/main/java/com/island/app/ui/IslandApp.kt`
- `app/src/main/java/com/island/app/ui/OnboardingScreen.kt`
- `app/src/main/java/com/island/app/ui/SettingsScreen.kt`
- `app/src/main/java/com/island/app/data/IslandConfig.kt`
- `app/src/main/java/com/island/app/data/DisplayGeometry.kt`
- `app/src/main/java/com/island/app/data/IslandConfigStore.kt`
- `app/src/main/java/com/island/app/capture/ScreenCapture.kt`
- `app/src/main/java/com/island/app/capture/AccessibilityScreenCapture.kt`
- `app/src/main/java/com/island/app/read/ScreenTextCollector.kt`
- `app/src/main/java/com/island/app/read/ScreenReader.kt`
- `app/src/main/java/com/island/app/target/TargetFinder.kt`
- `app/src/main/java/com/island/app/target/TreeTargetFinder.kt`
- `app/src/main/java/com/island/app/overlay/LocateUiState.kt`
