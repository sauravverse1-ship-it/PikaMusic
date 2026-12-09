package com.nexamusic.music.utils

import com.tencent.mmkv.MMKV

/**
 * Memory-mapped startup cache backed by MMKV so cold-start activity routing
 * never stalls on asynchronous Proto DataStore reads or main-thread runBlocking.
 */
internal object StartupFastCache {
    private const val STORE_ID = "startup_fast_cache"
    private const val KEY_FIRST_RUN_STATE = "first_run_state"
    private const val KEY_DEFAULT_OPEN_TAB = "default_open_tab"

    private const val STATE_UNKNOWN = -1
    private const val STATE_COMPLETED = 0
    private const val STATE_FIRST_RUN = 1

    private fun kv(): MMKV = MMKV.mmkvWithID(STORE_ID)

    fun getCachedIsFirstRun(): Boolean? =
        when (kv().decodeInt(KEY_FIRST_RUN_STATE, STATE_UNKNOWN)) {
            STATE_COMPLETED -> false
            STATE_FIRST_RUN -> true
            else -> null
        }

    fun setIsFirstRun(isFirstRun: Boolean) {
        kv().encode(KEY_FIRST_RUN_STATE, if (isFirstRun) STATE_FIRST_RUN else STATE_COMPLETED)
    }

    fun getDefaultOpenTab(): String? = kv().decodeString(KEY_DEFAULT_OPEN_TAB, null)

    fun setDefaultOpenTab(tab: String?) {
        if (tab == null) {
            kv().removeValueForKey(KEY_DEFAULT_OPEN_TAB)
        } else {
            kv().encode(KEY_DEFAULT_OPEN_TAB, tab)
        }
    }
}
