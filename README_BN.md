# ISP Reality Test — Android 11

এটি একটি native Android project (Java), minimum Android 6.0 এবং Android 11-এ চলার জন্য সেট করা। এটি এখনো compiled APK নয়; source project।

## ফিচার
- Cloudflare download endpoint দিয়ে throughput test
- Cloudflare upload endpoint দিয়ে upload test
- Cloudflare/Google endpoint-এ HTTP response time sample
- Ping estimate, jitter range, endpoint reachability
- 25 Mbps package comparison
- শেষ ৫টি test local history

## গুরুত্বপূর্ণ সীমাবদ্ধতা
- কোনো অ্যাপ ISP-কে bypass করে না। ফলাফল নির্ভর করে ISP routing, congestion, peering, Wi-Fi, device এবং test server-এর ওপর।
- বর্তমান build-এ download/upload test Cloudflare endpoint-নির্ভর; latency sample একাধিক hostname-এ যায়। এটিকে পূর্ণ multi-server benchmark বা ISP throttling-এর প্রমাণ বলা যাবে না।
- HTTP response time হলো application-level latency; এটি ICMP ping-এর সমান নয়।
- Cloudflare endpoint-এর নীতি/প্রাপ্যতা বদলালে test ব্যর্থ হতে পারে।

## APK বানানোর নিয়ম (Windows 10)
1. Android Studio ইনস্টল করো।
2. এই ZIP extract করো।
3. Android Studio → Open → extracted `ISPRealityTest_Android11` folder নির্বাচন করো।
4. Gradle sync শেষ হতে দাও (ইন্টারনেট লাগবে)।
5. Build → Build Bundle(s) / APK(s) → Build APK(s)।
6. APK সাধারণত `app/build/outputs/apk/debug/app-debug.apk`-এ তৈরি হবে।
7. ফোনে APK কপি করে install করো। প্রথমবার Android unknown-app install permission চাইতে পারে।

## Build settings
- applicationId: `com.rebeka.isprealitytest`
- minSdk: 23
- targetSdk: 30
- compileSdk: 35
- Java source; external runtime library নেই।


## Android ফোন থেকেই APK তৈরি
1. GitHub-এ একটি account খুলে New repository তৈরি করো।
2. এই ZIP extract করে সব project file (hidden `.github` folder-সহ) repository-তে upload করো।
3. Repository → Actions → Build Android APK → Run workflow চাপো।
4. Build শেষ হলে Actions run-এর নিচে Artifacts থেকে `ISP-Reality-Test-Android11` ZIP ডাউনলোড করো।
5. ZIP extract করলে APK পাবে। APK-তে tap করে install করো।
