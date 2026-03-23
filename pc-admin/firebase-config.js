// Firebase configuration for VaccineTracker PC Admin
// Pulled from google-services.json (project: vaccinetracker-1c232)

const firebaseConfig = {
  apiKey: "AIzaSyA6zMh4GmbTJgVx1IK4VoC6ndSG7Gj4b0c",
  authDomain: "vaccinetracker-1c232.firebaseapp.com",
  projectId: "vaccinetracker-1c232",
  storageBucket: "vaccinetracker-1c232.firebasestorage.app",
  messagingSenderId: "570410939018",
  appId: "1:570410939018:android:ba0c0df0b9f4a8c804b373"
};

// Initialize Firebase (compat mode — no build step required)
firebase.initializeApp(firebaseConfig);

const db = firebase.firestore();
