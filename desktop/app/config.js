// Настройки веб-приложения Firebase.
// Где взять: Firebase Console -> значок шестерёнки -> Project settings -> Your apps -> Web app -> SDK setup and configuration.
// Вставьте свои apiKey и appId между кавычками.
export const firebaseConfig = {
  apiKey: "AIzaSyCMhx4KIoMbU2PhF6UbRaKIeU6b-NvAunw",
  authDomain: "styleconnect-7f91c.firebaseapp.com",
  projectId: "styleconnect-7f91c",
  appId: "1:1083030072374:web:2a1b5b8654b801f4f2fc97"
};

// Адрес бесплатного сервера push-уведомлений (Cloudflare Worker), например https://styleconnect-push.ваше-имя.workers.dev
export const PUSH_URL = "https://styleconnect.slavadashkov12.workers.dev";
