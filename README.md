Native Android (Kotlin) SMS Auto Sender

---------------------------


What this project does:
- Foreground service polls Firestore collection `sms_tasks` for documents where `sent == false`.
- Sends SMS using SmsManager and marks `sent = true` on the document.
- Starts automatically on boot (BootReceiver).

Setup steps before building:
1) Place your Firebase `google-services.json` into `app/` (Android app credentials).
2) Enable necessary Firebase APIs and create `sms_tasks` collection with documents containing fields:
     recipient: "+919876543210"
     message: "Hello"
     sent: false
3) Build with Android Studio or via CLI:
     ./gradlew assembleRelease

Notes:
- This project uses a foreground service. On modern Android versions, background execution limits apply; using a foreground service with a notification increases reliability.
- The app requests SEND_SMS permission at runtime. Ensure the device allows SMS sending.
- You may need to handle carrier restrictions and Google Play policies if distributing via Play Store.
