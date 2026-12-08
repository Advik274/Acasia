package com.acasia.calls;

/** PCM input boundary; production always uses VoiceCapture, tests can feed synthetic audio. */
interface AudioInput extends AutoCloseable {float[] read();void close();}
