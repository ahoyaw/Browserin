package com.ahoyaw.browserin

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/** Statistik pemblokiran. Total jaringan dan kosmetik disimpan antar sesi. */
object Stats {
    val blockedTotal = AtomicLong()
    val cosmeticTotal = AtomicLong()

    /** Hanya untuk sesi ini. */
    val hostBytes = ConcurrentHashMap<String, AtomicLong>()
    val active = ConcurrentHashMap<String, AtomicInteger>()

    fun init() {
        blockedTotal.set(Prefs.sp.getLong("stat_blocked", 0L))
        cosmeticTotal.set(Prefs.sp.getLong("stat_cosmetic", 0L))
    }

    fun save() {
        Prefs.sp.edit()
            .putLong("stat_blocked", blockedTotal.get())
            .putLong("stat_cosmetic", cosmeticTotal.get())
            .apply()
    }

    fun reset() {
        blockedTotal.set(0)
        cosmeticTotal.set(0)
        hostBytes.clear()
        save()
    }

    fun onBlocked() {
        blockedTotal.incrementAndGet()
    }

    fun onCosmetic(n: Int) {
        cosmeticTotal.addAndGet(n.toLong())
    }

    fun onBytes(host: String, n: Int) {
        if (hostBytes.size > 600 && !hostBytes.containsKey(host)) hostBytes.clear()
        hostBytes.getOrPut(host) { AtomicLong() }.addAndGet(n.toLong())
    }

    fun open(host: String) {
        active.getOrPut(host) { AtomicInteger() }.incrementAndGet()
    }

    fun close(host: String) {
        val a = active[host] ?: return
        if (a.decrementAndGet() <= 0) active.remove(host, a)
    }

    fun bytesOf(host: String): Long = hostBytes[host]?.get() ?: 0L
}
