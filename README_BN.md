# AI Video alamin hossain rasel

এটি Android Studio-এর জন্য Kotlin + Jetpack Compose ভিত্তিক প্রাথমিক প্রজেক্ট।

## বর্তমান ফিচার
- White + Blue UI
- গল্প/আইডিয়া ইনপুট
- স্ক্রিপ্টের স্থানীয় খসড়া তৈরি
- Android Text-to-Speech দিয়ে বাংলা ভয়েস শোনার চেষ্টা
- পুরুষ/নারী ভয়েস পছন্দের UI
- প্রজেক্ট টেক্সট ফাইল হিসেবে অ্যাপের private external storage-এ সেভ

## গুরুত্বপূর্ণ সীমাবদ্ধতা
এই প্রথম সংস্করণটি এখনো Gemini API দিয়ে AI স্ক্রিপ্ট তৈরি করে না এবং ছবি/ভিডিও জেনারেশন বা MP4 রেন্ডার করে না। "AI স্ক্রিপ্টের খসড়া তৈরি" বোতামটি স্থানীয় টেমপ্লেট ব্যবহার করে। Android-এর বাংলা TTS ভয়েস এবং তার gender/voice variant ডিভাইসের TTS engine-এর ওপর নির্ভরশীল।

## APK বানানোর নিয়ম
1. Android Studio (JDK 17 সহ) ইনস্টল করুন।
2. ZIP extract করে `AI_Video_alamin_hossain_rasel` ফোল্ডার Open করুন।
3. Gradle Sync শেষ হতে দিন।
4. Build > Build Bundle(s) / APK(s) > Build APK(s) নির্বাচন করুন।
5. APK সাধারণত `app/build/outputs/apk/debug/app-debug.apk`-এ তৈরি হবে।

## পরের উন্নয়ন ধাপ
1. Gemini API-কে নিরাপদ backend দিয়ে যুক্ত করা (API key APK-তে hardcode করবেন না)।
2. দৃশ্যভিত্তিক ছবি যোগ করা।
3. Media3 Transformer দিয়ে ছবি+অডিও থেকে MP4 slideshow export।
4. লাইসেন্স-অনুমোদিত ব্যাকগ্রাউন্ড মিউজিক ও subtitle rendering।
5. আলাদা AI video provider API যুক্ত করা; সেগুলো সাধারণত সীমাহীন ফ্রি নয়।


## Gemini API সংযোগ (নতুন আপডেট)

Android অ্যাপে `Gemini দিয়ে স্ক্রিপ্ট তৈরি` বোতাম যোগ হয়েছে। এটি `backend/` ফোল্ডারের Node.js সার্ভারে POST করে। API key শুধু backend-এর `.env` ফাইলে থাকবে।

### Backend চালানো
1. কম্পিউটারে Node.js 18+ ইনস্টল করুন।
2. `backend` ফোল্ডারে টার্মিনাল খুলুন।
3. `npm install` চালান।
4. `.env.example` কপি করে `.env` বানান।
5. `.env`-এ `GEMINI_API_KEY`-এর জায়গায় নতুন API key বসান। পুরোনো প্রকাশিত key ব্যবহার করবেন না।
6. `npm start` চালান।

### Android URL
- Android Emulator: `http://10.0.2.2:3000/generate`
- বাস্তব ফোন: `http://আপনার-কম্পিউটারের-LAN-IP:3000/generate` (ফোন ও কম্পিউটার একই Wi-Fi-তে থাকতে হবে)
- Production: HTTPS backend URL ব্যবহার করুন। `usesCleartextTraffic=true` কেবল local development-এর সুবিধার জন্য; production-এ HTTPS বাধ্যতামূলক করুন।

### নিরাপত্তা
`.env` ফাইল Git-এ commit করবেন না। নতুন API key APK-তে বা Android source code-এ রাখবেন না। Public deployment-এর আগে authentication, rate limiting এবং abuse protection যোগ করুন।

### সীমাবদ্ধতা
এই আপডেটে Gemini দিয়ে স্ক্রিপ্ট তৈরি করার backend integration যোগ হয়েছে। এটি এখনো AI ছবি/ভিডিও তৈরি বা MP4 export করে না। Gemini model ID আপনার Google API project-এ উপলভ্য না হলে `.env`-এর `GEMINI_MODEL`-এ সমর্থিত model ID বসাতে হবে।


## শুধু Android ফোন দিয়ে APK বানানো (GitHub Actions)

1. Chrome থেকে https://github.com খুলে লগইন/অ্যাকাউন্ট তৈরি করুন।
2. New repository তৈরি করুন, যেমন `ai-video-studio`।
3. এই ZIP Extract করে প্রজেক্টের সব ফাইল repository-তে upload করুন। `.github/workflows/build-apk.yml`-ও upload হয়েছে কি না নিশ্চিত করুন।
4. Repository-এর Actions tab খুলুন। `Build Android APK` নির্বাচন করুন।
5. `Run workflow` চাপুন; না দেখালে main branch-এ একটি commit/push দিন।
6. Build সফল হলে workflow run-এর নিচে Artifacts থেকে `AI-Video-Studio-debug-APK` ডাউনলোড করুন।
7. Artifact ZIP Extract করে `app-debug.apk` ইনস্টল করুন।

সতর্কতা: `.env` বা কোনো API key GitHub-এ upload করবেন না। এটি debug APK তৈরি করে। Gemini backend আলাদাভাবে deploy না করলে Gemini বোতাম কাজ করবে না। এই সংস্করণে AI ছবি/ভিডিও তৈরি এবং MP4 export এখনো নেই।
