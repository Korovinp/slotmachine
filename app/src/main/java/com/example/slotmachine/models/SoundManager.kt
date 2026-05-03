package com.example.slotmachine.models

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import com.example.slotmachine.R
import java.util.*

class SoundManager(private val context: Context) {

    // Для коротких звуков (эффекты)
    private lateinit var soundPool: SoundPool
    private val soundMap = HashMap<String, Int>()

    // Для фоновой музыки
    private var backgroundMusic: MediaPlayer? = null

    // Для голосовых фраз
    private lateinit var voicePool: SoundPool
    private val voiceMap = HashMap<String, Int>()

    // Для контроля наложения звуков
    private var lastSpinSoundTime = 0L
    private var lastWinSoundTime = 0L
    private var lastLoseSoundTime = 0L
    private var lastVoiceTime = 0L

    // Интервалы между звуками (в миллисекундах)
    private val SPIN_INTERVAL = 500L      // Спин не чаще чем раз в 0.5 сек
    private val WIN_INTERVAL = 800L       // Выигрыш не чаще чем раз в 0.8 сек
    private val LOSE_INTERVAL = 600L      // Проигрыш не чаще чем раз в 0.6 сек
    private val VOICE_INTERVAL = 800L     // Голос не чаще чем раз в 0.8 сек

    // ID потоков для остановки
    private var currentWinStream = 0
    private var currentLoseStream = 0
    private var currentVoiceStream = 0

    private val handler = Handler(Looper.getMainLooper())

    init {
        setupSoundPool()
        setupVoicePool()
        loadSounds()
        loadVoices()
    }

    private fun setupSoundPool() {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(3)
            .setAudioAttributes(audioAttributes)
            .build()
    }

    private fun setupVoicePool() {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        voicePool = SoundPool.Builder()
            .setMaxStreams(2) // Только 1 голос одновременно (2 потока для плавности)
            .setAudioAttributes(audioAttributes)
            .build()
    }

    private fun loadSounds() {
        // Звуки для разных событий
        soundMap["lose"] = loadSound(R.raw.melstroi_i_ego_udacha)      // при проигрыше
        soundMap["win"] = loadSound(R.raw.blyat_million_dvesti_na_balanse) // при победе
        soundMap["grape"] = loadSound(R.raw.slivyyy_melstroi)           // при винограде
        soundMap["banana"] = loadSound(R.raw.banany_est_est_arbuzy_est_est) // при банане
    }

    private fun loadVoices() {
        // Голосовые фразы для символов
        voiceMap["🍇"] = loadVoice(R.raw.slivyyy_melstroi)              // виноград
        voiceMap["🍌"] = loadVoice(R.raw.banany_est_est_arbuzy_est_est) // банан
        // Для остальных символов пока нет звуков
    }

    private fun loadSound(resId: Int): Int {
        return soundPool.load(context, resId, 1)
    }

    private fun loadVoice(resId: Int): Int {
        return voicePool.load(context, resId, 1)
    }

    fun startBackgroundMusic() {
        try {
            // Фоновая музыка - dada_netnet_da_budet_bem
            backgroundMusic = MediaPlayer.create(context, R.raw.dada_netnet_da_budet_bem)
            backgroundMusic?.isLooping = true
            backgroundMusic?.setVolume(0.3f, 0.3f) // Уменьшили громкость фона
            backgroundMusic?.start()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun pauseBackgroundMusic() {
        backgroundMusic?.pause()
    }

    fun resumeBackgroundMusic() {
        backgroundMusic?.start()
    }

    fun stopBackgroundMusic() {
        backgroundMusic?.stop()
        backgroundMusic?.release()
        backgroundMusic = null
    }

    fun playGrapeSound() {
        playSound("grape", 1.0f)
    }

    fun playBananaSound() {
        playSound("banana", 1.0f)
    }

    fun playWinSound() {
        val currentTime = System.currentTimeMillis()

        // Проверяем интервал
        if (currentTime - lastWinSoundTime < WIN_INTERVAL) {
            return
        }

        // Останавливаем предыдущий звук выигрыша
        if (currentWinStream != 0) {
            soundPool.stop(currentWinStream)
        }

        soundMap["win"]?.let { soundId ->
            currentWinStream = soundPool.play(soundId, 1f, 1f, 1, 0, 1f)
            lastWinSoundTime = currentTime
        }
    }

    fun playLoseSound() {
        val currentTime = System.currentTimeMillis()

        // Проверяем интервал
        if (currentTime - lastLoseSoundTime < LOSE_INTERVAL) {
            return
        }

        // Останавливаем предыдущий звук проигрыша
        if (currentLoseStream != 0) {
            soundPool.stop(currentLoseStream)
        }

        soundMap["lose"]?.let { soundId ->
            currentLoseStream = soundPool.play(soundId, 1f, 1f, 1, 0, 1f)
            lastLoseSoundTime = currentTime
        }
    }

    private fun playSound(key: String, volume: Float = 0.5f) {
        soundMap[key]?.let { soundId ->
            soundPool.play(soundId, volume, volume, 1, 0, 1f)
        }
    }

    fun playSlotVoice(slotEmoji: String) {
        val currentTime = System.currentTimeMillis()

        // Проверяем интервал для голоса
        if (currentTime - lastVoiceTime < VOICE_INTERVAL) {
            return
        }

        // Останавливаем предыдущий голос
        if (currentVoiceStream != 0) {
            voicePool.stop(currentVoiceStream)
        }

        voiceMap[slotEmoji]?.let { voiceId ->
            currentVoiceStream = voicePool.play(voiceId, 1f, 1f, 1, 0, 1f)
            lastVoiceTime = currentTime
        }
    }

    fun playSpinSound() {
        val currentTime = System.currentTimeMillis()

        // Проверяем интервал для спина
        if (currentTime - lastSpinSoundTime < SPIN_INTERVAL) {
            return
        }

        // Для спина пока нет звука, просто обновляем время
        lastSpinSoundTime = currentTime
    }

    fun playCoinSound() {
        val currentTime = System.currentTimeMillis()

        // Проверяем интервал (можно использовать короткий интервал)
        if (currentTime - lastWinSoundTime < 300) { // 300 мс для монет
            return
        }

        // Для монет пока нет звука
        lastWinSoundTime = currentTime
    }

    fun stopAllSounds() {
        soundPool.autoPause()
        voicePool.autoPause()
        currentWinStream = 0
        currentLoseStream = 0
        currentVoiceStream = 0
        lastSpinSoundTime = 0
        lastWinSoundTime = 0
        lastLoseSoundTime = 0
        lastVoiceTime = 0
    }

    fun release() {
        stopAllSounds()
        soundPool.release()
        voicePool.release()
        backgroundMusic?.release()
    }
}