package com.serialcam.app

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "serial_state")

/**
 * 编号状态持久化仓库，用 DataStore 保存当前编号，
 * 保证 App 重启后编号不丢失、从上次的位置继续。
 */
class SerialRepository(private val context: Context) {

    private object Keys {
        val GROUP = intPreferencesKey("group")
        val SUBGROUP = intPreferencesKey("subgroup")
        val LETTER = stringPreferencesKey("letter")
        val SHOW_TIME = booleanPreferencesKey("show_time")
        val SHOW_DATE = booleanPreferencesKey("show_date")
    }

    /** 当前编号的 Flow */
    val currentSerial: Flow<SerialNumber> = context.dataStore.data.map { prefs ->
        SerialNumber(
            group = prefs[Keys.GROUP] ?: 1,
            subgroup = prefs[Keys.SUBGROUP] ?: 1,
            letter = (prefs[Keys.LETTER] ?: "a").firstOrNull() ?: 'a'
        )
    }

    val showTime: Flow<Boolean> = context.dataStore.data.map { it[Keys.SHOW_TIME] ?: true }
    val showDate: Flow<Boolean> = context.dataStore.data.map { it[Keys.SHOW_DATE] ?: true }

    /** 保存编号 */
    suspend fun save(serial: SerialNumber) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GROUP] = serial.group
            prefs[Keys.SUBGROUP] = serial.subgroup
            prefs[Keys.LETTER] = serial.letter.toString()
        }
    }

    suspend fun setShowTime(value: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_TIME] = value }
    }

    suspend fun setShowDate(value: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_DATE] = value }
    }
}
