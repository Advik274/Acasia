package com.acasia.calls;

/** The debug comparison can never bypass an enabled owner gate. */
final class SpeechChoice {
    static boolean shared(int api,boolean owner,boolean debug,String choice,boolean fallback){
        return owner||api>=33&&!fallback&&!(debug&&"standard".equals(choice));
    }
    static boolean fallbackAllowed(boolean owner,boolean debug,String choice){return !owner&&(!debug||"auto".equals(choice));}
}
