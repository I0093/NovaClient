# Nova Client

Nova Client is a free and open-source VPN/proxy client for Android, built on the Xray core. It supports VMess, VLESS, Shadowsocks, SOCKS, HTTP, Trojan, WireGuard, Hysteria2, MASQUE (Aether) and more, with subscriptions, proxy chains, per-app proxy, and a Persian-first, multilingual interface (Persian, English, Arabic, Azerbaijani, Bengali, Bakhtiari, Brazilian Portuguese, Russian, Vietnamese, and Chinese).

Nova Client is a client only — it does not provide servers or subscriptions. You bring your own server configurations.

## Features

- Protocols: VMess, VLESS (incl. REALITY/Vision), Shadowsocks, SOCKS, HTTP, Trojan, WireGuard, Hysteria2, MASQUE/Aether, Psiphon
- Import by QR code, clipboard, local file, and subscription URL (with traffic/expiry display)
- Proxy chains and policy groups
- Real-time speed graph, session timer and usage, exit IP/country/city display
- Per-app proxy, routing rules, geofiles
- Persian-first multilingual interface (RTL); all numbers in Latin digits

## Privacy

No accounts, no ads, no analytics, no tracking. Configurations stay on your device. See the [Privacy Policy](PRIVACY.md).

## Building

Requirements: Android Studio with JDK 17+ and Android SDK 37.1.

The native libraries are prebuilt; no Rust/Go/NDK build is needed:

1. Download `libv2ray.aar` from the AndroidLibXrayLite releases and place it in `NovaClient/app/libs/`.
2. Place the required native `.so` libraries in `NovaClient/app/libs/arm64-v8a/`.
3. Build: `./gradlew :app:assemblePlaystoreDebug` and run tests with `./gradlew :app:testPlaystoreDebugUnitTest`.

## License

Nova Client is licensed under the [GNU General Public License v3.0](LICENSE).

Nova Client uses the Xray-core engine. Third-party components and their licenses are listed in the app under About → Open Source Licenses and in the source notices.

---

# Nova Client — فارسی

Nova Client یک کلاینت رایگان و متن‌باز VPN/پروکسی برای اندروید بر پایه هسته Xray است: پشتیبانی از VMess و VLESS و Shadowsocks و SOCKS و HTTP و Trojan و WireGuard و Hysteria2 و MASQUE (Aether)، اشتراک با نمایش مصرف، زنجیره پروکسی، پروکسی به‌ازای برنامه و رابط کاربری فارسی‌محور و چندزبانه (فارسی، انگلیسی، عربی، آذربایجانی، بنگالی، بختیاری، پرتغالی برزیل، روسی، ویتنامی و چینی).

Nova Client فقط یک کلاینت است و سرور یا اشتراک ارائه نمی‌دهد؛ کانفیگ سرور را خودتان وارد می‌کنید.

## حریم خصوصی

بدون حساب کاربری، تبلیغات، آمارگیری و ردیابی. کانفیگ‌ها روی گوشی شما می‌مانند. سیاست حریم خصوصی در فایل PRIVACY.md است.

## مجوز

Nova Client تحت مجوز GPL-3.0 منتشر می‌شود و از هسته Xray استفاده می‌کند. اجزای شخص ثالث و مجوزهایشان در برنامه در بخش About → Open Source Licenses و در اعلان‌های سورس آمده است.
