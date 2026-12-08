package com.acasia.calls;

/** Retrying never extends the incoming episode's deadline. */
final class ListeningPolicy {
    static boolean automaticError(int code){return code>=1&&code<=8||code==10||code==11;}
    static long delay(int errors){return Math.min(2000,500L<<Math.min(2,Math.max(0,errors-1)));}
    static boolean mayRetry(long now,long deadline,boolean active){return active&&now<deadline;}
}
