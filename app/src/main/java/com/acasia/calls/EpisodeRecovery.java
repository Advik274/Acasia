package com.acasia.calls;

/** Unknown provider state preserves ownership; a fresh cellular ring can displace an unowned stale WhatsApp record. */
final class EpisodeRecovery {
    static boolean expire(boolean live,boolean known,boolean ringing,boolean staleWhatsApp,boolean cellularRing){
        return known&&!ringing||!live&&staleWhatsApp&&cellularRing&&!ringing;
    }
}
