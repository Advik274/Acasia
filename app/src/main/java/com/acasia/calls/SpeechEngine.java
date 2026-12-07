package com.acasia.calls;
import android.content.Intent;
/** All engines must remain strictly on device and release capture synchronously. */
interface SpeechEngine extends AutoCloseable {void start(Intent request);void close();}
