package de.tadris.fitness.recording.announcement.interval;

import android.content.Context;
import android.media.AudioManager;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import java.util.Locale;

import de.tadris.fitness.recording.announcement.VoiceAnnouncements;

public class IntervalTextToSpeech {
    private final AudioManager audioManager;
    private TextToSpeech textToSpeech;
    private VoiceAnnouncements.VoiceAnnouncementCallback callback;
    private int speakId = 1;

    public IntervalTextToSpeech(
            @org.jetbrains.annotations.NotNull Context context,
            VoiceAnnouncements.VoiceAnnouncementCallback callback
    ) {
        this.callback = callback;
        this.audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        textToSpeech = new TextToSpeech(context, this::ttsReady);
    }

    public void speak(String whatToSay) {
        textToSpeech.speak(whatToSay, TextToSpeech.QUEUE_ADD, null, "interval_announcement" + (++speakId));
    }

    private void ttsReady(int status) {
        boolean ttsAvailable = status == TextToSpeech.SUCCESS && textToSpeech.setLanguage(Locale.getDefault()) >= 0;
        if (ttsAvailable) {
            textToSpeech.setOnUtteranceProgressListener(new TextToSpeechListener());
        }
        callback.onVoiceAnnouncementIsReady(ttsAvailable);
    }

    private class TextToSpeechListener extends UtteranceProgressListener {

        @Override
        public void onStart(String utteranceId) {
            audioManager.requestAudioFocus(null, AudioManager.STREAM_SYSTEM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK);
        }

        @Override
        public void onDone(String utteranceId) {
            audioManager.abandonAudioFocus(null);
        }

        @Override
        public void onError(String utteranceId) {
        }
    }


}
