# NetViva Pro — Networking Interview & Viva Preparation App

একটি আধুনিক বাংলা+ইংরেজি নেটওয়ার্কিং ভাইভা ও ইন্টারভিউ প্রস্তুতি অ্যান্ড্রয়েড অ্যাপ (Jetpack Compose, Material 3, Room Offline DB, Firebase Google Sign-In & Firestore Sync)।

## ১. GitHub-এ প্রকাশ ও প্রথমবার APK তৈরি

1. **AI Studio থেকে GitHub-এ পুশ করুন** (Settings মেনু → Push to GitHub) অথবা প্রজেক্ট ZIP ডাউনলোড করে আপনার GitHub রিপোজিটরিতে পুশ করুন।
2. আপনার GitHub রিপোজিটরির **Actions** ট্যাবে যান → **Build & Publish NetViva Pro APK** ওয়ার্কফ্লো সিলেক্ট করে **Run workflow** চাপুন (ট্যাগ `v1.0.0` দিন)।
3. বিল্ড শেষ হলে রিপোজিটরির **Releases** সেকশনে `NetVivaPro-v1.0.0.apk` তৈরি হয়ে যাবে। (GitHub Actions থেকে তৈরি APK-তে আপনার `owner/repo` স্বয়ংক্রিয়ভাবে যুক্ত থাকে, তাই ইউজারদের আলাদা করে রিপো নাম বসাতে হবে না।)

## ২. ফোনে ইনস্টল এবং একাধিক ইউজারকে ইমেইলে ইনস্টল লিংক পাঠানো

- **নিজের ফোনে ইনস্টল:** ফোনের ব্রাউজারে আপনার রিপোজিটরির `https://github.com/<username>/<repo>/releases/latest` খুলে `.apk` ফাইলটি ডাউনলোড করে ইনস্টল করুন।
- **একসাথে একাধিক ইউজারকে ইনস্টল লিংক পাঠানো:**
  - অ্যাপের উপরের ডানদিকের ক্লাউড আইকনে ট্যাপ করে **একাধিক ইউজারকে ইনস্টল লিংক ইমেইল করুন** সেকশনে সব ইউজারের Gmail ঠিকানা কমা (`,`) দিয়ে লিখে **Gmail-এ পাঠান** চাপুন (গোপনীয়তার জন্য সবাই BCC-তে লিংক পাবে)।
  - অথবা উপরের `releases/latest` লিংকটি কপি করে সরাসরি Gmail / WhatsApp-এ শেয়ার করুন।

## ৩. বারবার রি-ইনস্টল ছাড়াই অ্যাপ আপডেট ও লগইন বাটন গেটিং

- **প্রশ্ন, উত্তর, ফর্মুলা ও ভাইভা কনটেন্ট আপডেট (পুনরায় APK ইনস্টল ছাড়াই):**
  - `docs/questions_sync_template.json` ফাইলে `version` সংখ্যা বাড়িয়ে GitHub `main` ব্রাঞ্চে পুশ করুন।
  - ইউজারদের ফোনে অ্যাপ খুললেই সিস্টেম নোটিফিকেশন ও লগইন স্ক্রিনে **আপডেট করুন** অপশন দেখাবে (আপডেট না হওয়া পর্যন্ত Login বাটন নিষ্ক্রিয় থাকবে); **আপডেট করুন** বাটনে ট্যাপ করে আপডেট সফল হলেই সাথে সাথে **Sign in with Google** বাটন চালু হবে।
- **নতুন APK রিলিজ (UI/কোড আপডেট):**
  - `app/build.gradle.kts`-এ `versionName` (যেমন `"1.0.1"`) বাড়িয়ে `v1.0.1` ট্যাগ পুশ করুন। সব APK একই কী-স্টোর (`debug.keystore.base64`) দিয়ে সাইনড থাকায় ইউজাররা আগের অ্যাপ আনইনস্টল না করেই সরাসরি আপডেট করতে পারবেন।

## ৪. GitHub-এ পুশ করলেই সব ইউজারের Gmail ইনবক্সে স্বয়ংক্রিয় মেসেজ পাঠানো

আপনার GitHub রিপোজিটরির **Settings → Secrets and variables → Actions → New repository secret**-এ নিচের ৩টি Secret যোগ করুন:
1. `GMAIL_USERNAME` — আপনার নিজের Gmail ঠিকানা (যেমন `yourname@gmail.com`)
2. `GMAIL_APP_PASSWORD` — আপনার Google অ্যাকাউন্টের ১৬-সংখ্যার App Password (2-Step Verification চালু করে তৈরি করুন)
3. `USER_EMAILS` — সব ইউজারের Gmail ঠিকানা কমা দিয়ে (যেমন `user1@gmail.com, user2@gmail.com`)

এরপর আপনি যখনই `docs/questions_sync_template.json` আপডেট করে GitHub-এ পুশ করবেন বা নতুন Release প্রকাশ করবেন, সাথে সাথেই সবার Gmail ইনবক্সে আপডেট নোটিফিকেশন মেইল চলে যাবে।
