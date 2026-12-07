package com.acasia.calls;
import android.content.*;
import android.speech.*;
final class OnDeviceSpeechEngine implements SpeechEngine {
    private SpeechRecognizer recognizer;
    OnDeviceSpeechEngine(Context c,RecognitionListener listener) {
        if(!SpeechRecognizer.isOnDeviceRecognitionAvailable(c))throw new IllegalStateException("No offline recognizer");
        recognizer=SpeechRecognizer.createOnDeviceSpeechRecognizer(c);recognizer.setRecognitionListener(listener);
    }
    public void start(Intent request) {if(recognizer!=null)recognizer.startListening(request);}
    public void close() {SpeechRecognizer old=recognizer;recognizer=null;if(old!=null){try{old.cancel();}finally{old.destroy();}}}
}
