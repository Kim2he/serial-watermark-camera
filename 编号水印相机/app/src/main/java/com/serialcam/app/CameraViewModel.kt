package com.serialcam.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CameraViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = SerialRepository(application)

    /** 当前编号 */
    val serial: StateFlow<SerialNumber> = repo.currentSerial
        .stateIn(viewModelScope, SharingStarted.Eagerly, SerialNumber.DEFAULT)

    /** 是否显示时间水印 */
    val showTime: StateFlow<Boolean> = repo.showTime
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /** 是否显示日期水印 */
    val showDate: StateFlow<Boolean> = repo.showDate
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /** 拍照成功后的临时提示（如"已保存 1-2-a"） */
    val lastSaved = MutableStateFlow<String?>(null)

    /**
     * 拍完一张照片后调用：编号自动递增到下一张，并返回刚刚拍的那张的编号。
     * 返回的编号是"已拍摄"的编号，用于烧录水印和保存文件名。
     */
    fun onPhotoTaken(): SerialNumber {
        val taken = serial.value
        val next = taken.next()
        viewModelScope.launch { repo.save(next) }
        lastSaved.value = taken.toString()
        return taken
    }

    /** 手动切换到大组的下一组 */
    fun nextGroup() {
        viewModelScope.launch { repo.save(serial.value.nextGroup()) }
    }

    /** 手动切换到大组的上一组 */
    fun prevGroup() {
        viewModelScope.launch { repo.save(serial.value.prevGroup()) }
    }

    /** 重置编号到 1-1-a */
    fun reset() {
        viewModelScope.launch { repo.save(SerialNumber.DEFAULT) }
    }

    fun setShowTime(value: Boolean) {
        viewModelScope.launch { repo.setShowTime(value) }
    }

    fun setShowDate(value: Boolean) {
        viewModelScope.launch { repo.setShowDate(value) }
    }

    fun clearLastSaved() {
        lastSaved.value = null
    }
}
