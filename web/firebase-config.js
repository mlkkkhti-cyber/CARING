// Shared Firebase backend configuration matching Android app (google-services.json & firebase_applet_config.xml)
// Using the exact same projectId and named Firestore databaseId enables live sync between Web/iPhone and Android.
export const FIREBASE_CONFIG = {
  apiKey: "AIzaSyAhfBpHD7J-BBuVB-S-SlI1rHDaLPFF7N4",
  authDomain: "gen-lang-client-0589562018.firebaseapp.com",
  projectId: "gen-lang-client-0589562018",
  storageBucket: "gen-lang-client-0589562018.firebasestorage.app",
  messagingSenderId: "797048092227",
  appId: "1:797048092227:web:c820ed737ec7477d940984"
};

export const FIRESTORE_DATABASE_ID = "ai-studio-android-caring-c820ed73-7ec7-477d-9409-84c75ff88d8c";

// Roboflow endpoint matches Android CarDetectorService.kt.
// API key is intentionally NOT hardcoded; users enter their own key once in Profile Settings (saved to localStorage).
export const ROBOFLOW_ENDPOINT = "https://detect.roboflow.com/car-make-and-model-recognition/2";
export const ROBOFLOW_CONFIDENCE_THRESHOLD = 0.80;

export const SUPPORT_EMAIL = "mlkkkhti@gmail.com";
export const WEEKLY_CAPTURE_LIMIT = 250;
export const MAX_PHOTO_BASE64_LEN = 420000; // safely below firestore.rules 450000 cap
