package com.beeeam.runpot.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.core.content.getSystemService
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import java.util.Locale

/**
 * 운동 중 안내 문장을 기기의 TextToSpeech 로 읽어 준다.
 *
 * 읽는 동안에는 음악 등 다른 소리를 줄이고(ducking), 다 읽으면 원래대로 돌려준다.
 * TextToSpeech 엔진은 처음 쓸 때 만들고, 운동이 끝나면 [release] 로 정리한다. 엔진이 준비되기 전에 들어온 문장은 모았다가 준비되면 읽는다.
 *
 * TextToSpeech 콜백은 다른 스레드에서 오므로 모든 상태 변경은 메인 스레드에서 한다.
 *
 * @param context 그래프에서 주입되는 Application Context. 운동 화면이 닫혀도 안내가 이어지도록 Activity 에 묶이지 않는다.
 */
@SingleIn(AppScope::class)
@Inject
class VoiceAnnouncer(
    private val context: Context,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager: AudioManager? = context.getSystemService()

    private var tts: TextToSpeech? = null
    private var isReady = false
    private val pending = mutableListOf<String>()

    /** 지금 읽고 있거나 읽을 차례인 문장 수. 0 이 되면 다른 소리를 원래대로 돌린다. */
    private var queuedCount = 0
    private var focusRequest: AudioFocusRequest? = null

    /** [release] 를 불렀지만 읽던 문장이 남아 있어, 다 읽은 뒤 엔진을 정리해야 하는지 여부. */
    private var releaseWhenIdle = false

    /** [text] 를 앞선 문장 뒤에 이어서 읽는다. */
    fun announce(text: String) {
        mainHandler.post {
            // 정리를 기다리는 중에 새 안내가 오면(다른 운동을 바로 시작 등) 엔진을 계속 쓴다.
            releaseWhenIdle = false
            val engine = tts ?: createEngine().also { tts = it }
            if (isReady) speak(engine, text) else pending += text
        }
    }

    /**
     * 엔진을 정리한다. 운동을 마쳐 더 안내할 것이 없을 때 부른다.
     *
     * 완료 안내처럼 읽고 있는 문장이 있으면 끝까지 읽은 뒤 정리한다.
     * 엔진은 메모리와 오디오 연결을 쥐고 있으므로 쓰지 않을 때 붙잡아 두지 않는다. 다음 [announce] 때 다시 만든다.
     */
    fun release() {
        mainHandler.post {
            if (queuedCount > 0 || pending.isNotEmpty()) {
                releaseWhenIdle = true
                return@post
            }
            shutdownEngine()
        }
    }

    private fun shutdownEngine() {
        releaseWhenIdle = false
        tts?.stop()
        tts?.shutdown()
        tts = null
        isReady = false
        pending.clear()
        queuedCount = 0
        abandonFocus()
    }

    private fun createEngine(): TextToSpeech {
        lateinit var engine: TextToSpeech
        engine = TextToSpeech(context) { status ->
            mainHandler.post { onEngineInit(engine, status) }
        }
        return engine
    }

    private fun onEngineInit(engine: TextToSpeech, status: Int) {
        // 기다리는 동안 release() 로 정리됐거나 새 엔진으로 바뀌었다면 이 엔진은 쓰지 않는다.
        if (tts !== engine) return
        if (status != TextToSpeech.SUCCESS) {
            Log.e(TAG, "TextToSpeech init failed: $status")
            // 실패한 엔진을 붙잡아 두면 이후 문장이 준비를 기다리며 쌓이기만 하므로 버린다. 다음 안내 때 새 엔진으로 다시 시도한다.
            engine.shutdown()
            tts = null
            pending.clear()
            releaseWhenIdle = false
            return
        }
        // 안내 문장이 한국어라 한국어로 읽는다. 한국어 음성이 없는 기기에서는 기본 음성으로 읽게 둔다.
        val result = engine.setLanguage(Locale.KOREAN)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            Log.w(TAG, "Korean voice is not available: $result")
        }
        engine.setAudioAttributes(SpeechAttributes)
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) {
                mainHandler.post { onUtteranceEnded(engine) }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                mainHandler.post { onUtteranceEnded(engine) }
            }
        })
        isReady = true
        pending.forEach { speak(engine, it) }
        pending.clear()
    }

    private fun speak(engine: TextToSpeech, text: String) {
        if (queuedCount == 0) requestFocus()
        val result = engine.speak(text, TextToSpeech.QUEUE_ADD, null, "announce-${nextUtteranceId++}")
        if (result == TextToSpeech.SUCCESS) queuedCount++ else if (queuedCount == 0) abandonFocus()
    }

    private fun onUtteranceEnded(engine: TextToSpeech) {
        // release() 로 정리한 엔진의 늦은 콜백이 새 엔진의 남은 문장 수를 줄이지 않게 한다.
        if (tts !== engine || queuedCount == 0) return
        queuedCount--
        if (queuedCount == 0) {
            abandonFocus()
            if (releaseWhenIdle) shutdownEngine()
        }
    }

    /** 음악 앱이 소리를 잠깐 줄이도록 짧은 오디오 포커스를 요청한다. 거절돼도 안내는 그대로 읽는다. */
    private fun requestFocus() {
        val manager = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(SpeechAttributes)
                .build()
            focusRequest = request
            manager.requestAudioFocus(request)
        } else {
            @Suppress("DEPRECATION")
            manager.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        }
    }

    private fun abandonFocus() {
        val manager = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { manager.abandonAudioFocusRequest(it) }
            focusRequest = null
        } else {
            @Suppress("DEPRECATION")
            manager.abandonAudioFocus(null)
        }
    }

    private var nextUtteranceId = 0L

    private companion object {
        const val TAG = "VoiceAnnouncer"

        /** 내비게이션 안내처럼 다른 소리 위에 잠깐 얹히는 음성으로 분류해, 음악 앱이 멈추지 않고 소리만 줄이게 한다. */
        val SpeechAttributes: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }
}
