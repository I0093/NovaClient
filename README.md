# Nova Client

Nova Client is a free and open-source VPN/proxy client for Android, built on the Xray core. It supports VMess, VLESS, Shadowsocks, SOCKS, HTTP, Trojan, WireGuard, Hysteria2, MASQUE (Aether) and more, with subscriptions, proxy chains, per-app proxy, and a Persian-first, fully bilingual (Persian/English) interface.

Nova Client is a client only — it does not provide servers or subscriptions. You bring your own server configurations.

## Features

- Protocols: VMess, VLESS (incl. REALITY/Vision), Shadowsocks, SOCKS, HTTP, Trojan, WireGuard, Hysteria2, MASQUE/Aether, Psiphon
- Import by QR code, clipboard, local file, and subscription URL (with traffic/expiry display)
- Proxy chains and policy groups
- Real-time speed graph, session timer and usage, exit IP/country/city display
- Per-app proxy, routing rules, geofiles
- Persian (RTL) and English interface; all numbers in Latin digits

## Privacy

No accounts, no ads, no analytics, no tracking. Configurations stay on your device. See the [Privacy Policy](PRIVACY.md).

## Building

Requirements: Android Studio with JDK 17+ and Android SDK 37.1.

The native libraries are prebuilt; no Rust/Go/NDK build is needed:

1. Download `libv2ray.aar` from the AndroidLibXrayLite releases and place it in `V2rayNG/app/libs/`.
2. Extract the five `.so` files from `lib/arm64-v8a/` of the official PattNG arm64 APK into `V2rayNG/app/libs/arm64-v8a/`.
3. Build: `./gradlew :app:assemblePlaystoreDebug` and run tests with `./gradlew :app:testPlaystoreDebugUnitTest`.

## License and credits

Nova Client is licensed under the [GNU General Public License v3.0](LICENSE).

It is based on [PattNG](https://github.com/patterniha/PattNG) by patterniha, which is based on [v2rayNG](https://github.com/2dust/v2rayNG) by 2dust, and uses the [Xray-core](https://github.com/XTLS/Xray-core) engine. Third-party components and their licenses are listed in the app under About → Open Source Licenses. All credit for the original work belongs to its authors; Nova Client's own contributions are its interface design and Persian-first experience.

---

# Nova Client — فارسی

Nova Client یک کلاینت رایگان و متن‌باز VPN/پروکسی برای اندروید بر پایه هسته Xray است: پشتیبانی از VMess و VLESS و Shadowsocks و SOCKS و HTTP و Trojan و WireGuard و Hysteria2 و MASQUE (Aether)، اشتراک با نمایش مصرف، زنجیره پروکسی، پروکسی به‌ازای برنامه و رابط کاربری فارسی‌محور و دوزبانه (فارسی/انگلیسی).

Nova Client فقط یک کلاینت است و سرور یا اشتراک ارائه نمی‌دهد؛ کانفیگ سرور را خودتان وارد می‌کنید.

## حریم خصوصی

بدون حساب کاربری، تبلیغات، آمارگیری و ردیابی. کانفیگ‌ها روی گوشی شما می‌مانند. سیاست حریم خصوصی در فایل PRIVACY.md است.

## مجوز و اعتبار

Nova Client تحت مجوز GPL-3.0 منتشر می‌شود و بر پایه PattNG (از patterniha) و v2rayNG (از 2dust) و هسته Xray ساخته شده است. اعتبار کار اصلی از آنِ سازندگان آن‌هاست؛ سهم Nova Client طراحی رابط کاربری و تجربه فارسی‌محور آن است.
