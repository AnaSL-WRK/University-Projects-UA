// Import the functions you need from the SDKs you need
import { initializeApp } from "firebase/app";
import { getAnalytics } from "firebase/analytics";
// TODO: Add SDKs for Firebase products that you want to use
// https://firebase.google.com/docs/web/setup#available-libraries

// Your web app's Firebase configuration
// For Firebase JS SDK v7.20.0 and later, measurementId is optional
const firebaseConfig = {
  apiKey: "AIzaSyACz6KopFM-fvxqEe2Yy-DgvhHNUFa5fU4",
  authDomain: "ies-projetofinal-frontend.firebaseapp.com",
  projectId: "ies-projetofinal-frontend",
  storageBucket: "ies-projetofinal-frontend.appspot.com",
  messagingSenderId: "156221312864",
  appId: "1:156221312864:web:f13bcf31b7fe22c8989805",
  measurementId: "G-H6EVTCGCL4"
};

// Initialize Firebase
const app = initializeApp(firebaseConfig);
const analytics = getAnalytics(app);