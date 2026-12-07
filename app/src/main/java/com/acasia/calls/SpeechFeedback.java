package com.acasia.calls;

/** Android SpeechRecognizer public error codes, kept platform-free for policy tests. */
final class SpeechFeedback {
    static String message(int code) {
        switch (code) {
            case 7: return "Didn't catch that. Tap Listen again, or use a button.";
            case 6: return "No speech heard. Tap Listen again when ready.";
            case 9: return "Microphone permission is missing. Grant it in Acasia settings.";
            case 8: return "Microphone or recognizer is busy. Another assistant may be listening.";
            case 12: return "This recognition language is not supported on this device.";
            case 13: return "The offline language model is not installed. Check voice settings.";
            default: return "Offline speech unavailable ("+code+"). Use a button or try again.";
        }
    }
    static boolean retryable(int code) { return code==6 || code==7 || code==8 || code==4 || code==11; }
}
