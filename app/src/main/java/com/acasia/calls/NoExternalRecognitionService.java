package com.acasia.calls;

import android.content.Intent;
import android.os.RemoteException;
import android.speech.RecognitionService;
import android.speech.SpeechRecognizer;

/** Required assistant metadata component; refuses generic dictation. No audio capture. */
public class NoExternalRecognitionService extends RecognitionService {
    @Override protected void onStartListening(Intent intent, Callback callback) {
        try { callback.error(SpeechRecognizer.ERROR_CLIENT); } catch (RemoteException ignored) { }
    }
    @Override protected void onStopListening(Callback callback) {
        try { callback.error(SpeechRecognizer.ERROR_CLIENT); } catch (RemoteException ignored) { }
    }
    @Override protected void onCancel(Callback callback) { }
}
