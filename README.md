# NetViva Pro — Networking Interview & Viva Preparation App

একটি আধুনিক বাংলা+ইংরেজি নেটওয়ার্কিং ভাইভা ও ইন্টারভিউ প্রস্তুতি অ্যান্ড্রয়েড অ্যাপ (Jetpack Compose, Material 3, Room Offline DB, Firebase Google Sign-In & Firestore Sync)।

## GitHub-এ প্রকাশ ও APK তৈরি (প্রথমবার)

1. **AI Studio থেকে GitHub-এ পুশ করুন** (Settings মেনু → Push to GitHub) অথবা প্রজেক্ট ZIP ডাউনলোড করে আপনার GitHub রিপোজিটরিতে পুশ করুন।
2. আপনার GitHub রিপোজিটরির **Actions** ট্যাবে যান → **Build & Publish NetViva Pro APK** ওয়ার্কফ্লো সিলেক্ট করে **Run workflow** চাপুন (ট্যাগ `v1.0.0` দিন)।
3. বিল্ড শেষ হলে রিপোজিটরির **Releases** সেকশনে `NetVivaPro-v1.0.0.apk` ফাইলটি পাওয়া যাবে।

## ফোনে ইনস্টল করার পদ্ধতি

- আপনার অ্যান্ড্রয়েড ফোনের ব্রাউজারে GitHub রিপোজিটরির **Releases** পেজ খুলুন (`https://github.com/<username>/<repo>/releases/latest`)।
- `NetVivaPro-v1.0.0.apk` ডাউনলোড করে ফাইলটিতে ট্যাপ করুন এবং **Install unknown apps** অনুমতি দিয়ে ইনস্টল করুন।
- ইনস্টলের পর অ্যাপের উপরের ডানদিকের **Cloud Sync আইকনে** ট্যাপ করে আপনার GitHub রিপোজিটরি (`username/repo`) সেভ করুন এবং **ফোনে আপডেট নটিফিকেশন** চালু করুন।

## ভবিষ্যতে নতুন আপডেট ও অটো-নোটিফিকেশন পাঠানোর নিয়ম

- **নতুন প্রশ্ন বা ফর্মুলা যোগ করতে:** `docs/questions_sync_template.json` ফাইলে `version` সংখ্যা বাড়িয়ে GitHub-এ পুশ করুন। অ্যাপ চালুর সাথে সাথেই নতুন প্রশ্ন অফলাইন ডাটাবেজে সিঙ্ক হবে ও নোটিফিকেশন দেখাবে।
- **নতুন অ্যাপ ভার্সন (APK) রিলিজ করতে:** `app/build.gradle.kts`-এ `versionName` (যেমন `"1.0.1"`) আপডেট করে `v1.0.1` ট্যাগ পুশ করুন (`git tag v1.0.1 && git push origin v1.0.1`)। GitHub Actions নতুন APK রিলিজ তৈরি করবে এবং ব্যবহারকারীদের অ্যাপে সাথে সাথেই নতুন আপডেটের নোটিফিকেশন চলে যাবে।
