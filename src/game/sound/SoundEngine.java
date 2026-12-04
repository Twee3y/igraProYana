package game.sound;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.util.*;

/**
 * Процедурный звуковой движок: все звуки синтезируются математически (без аудиофайлов)
 * и микшируются в отдельном потоке. Плюс динамический 8-битный бас/бит,
 * который ускоряется во время битвы с боссом (отключается кнопкой M вместе со звуком).
 */
public class SoundEngine {
    public enum SoundType {
        SHOOT, DOUBLE_SHOT, HIT, EXPLOSION, DASH, HEAL, POWERUP, OIL_BREAK,
        BOSS_SPAWN, BOSS_DASH, PLAYER_HURT, VICTORY, ROCKET, ULTIMATE, RELOAD
    }

    private static final float SAMPLE_RATE = 22050f;
    private final Map<SoundType, short[]> cache = new EnumMap<>(SoundType.class);
    private final List<ActiveSound> active = new ArrayList<>();
    private volatile boolean muted = false;
    private volatile boolean musicOn = false;
    private volatile boolean bossMode = false;
    private boolean available = false;

    // Басовая линия (8 восьмых нот, зацикливается)
    private short[][] bassPattern;
    private int bassPatternLength;

    static class ActiveSound {
        final short[] samples;
        final float volume;
        int pos = 0;

        ActiveSound(short[] samples, float volume) {
            this.samples = samples;
            this.volume = volume;
        }
    }

    public SoundEngine() {
        generateAll();
        startMixerThread();
    }

    public boolean isMuted() {
        return muted;
    }

    public void toggleMute() {
        muted = !muted;
    }

    /** Вызывается каждый тик: включает/выключает бас и меняет его темп. */
    public void setMusic(boolean on, boolean bossFight) {
        musicOn = on;
        bossMode = bossFight;
    }

    public void play(SoundType type) {
        if (muted || !available) return;
        short[] s = cache.get(type);
        if (s == null) return;
        synchronized (active) {
            if (active.size() < 24) {
                active.add(new ActiveSound(s, 0.45f));
            }
        }
    }

    private void startMixerThread() {
        Thread t = new Thread(() -> {
            AudioFormat fmt = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
            try (SourceDataLine line = AudioSystem.getSourceDataLine(fmt)) {
                line.open(fmt, 2048);
                line.start();
                available = true;

                final int chunkSamples = 256;
                final byte[] buf = new byte[chunkSamples * 2];
                final int[] mix = new int[chunkSamples];
                double bassCountdown = 0;
                int bassIdx = 0;

                while (true) {
                    Arrays.fill(mix, 0);
                    synchronized (active) {
                        Iterator<ActiveSound> it = active.iterator();
                        while (it.hasNext()) {
                            ActiveSound as = it.next();
                            for (int i = 0; i < chunkSamples && as.pos < as.samples.length; i++, as.pos++) {
                                mix[i] += (int) (as.samples[as.pos] * as.volume);
                            }
                            if (as.pos >= as.samples.length) {
                                it.remove();
                            }
                        }
                    }

                    // Динамический бас: темп 96 BPM в обычном бою, ~150 BPM против босса
                    if (musicOn && !muted && bassPattern != null) {
                        bassCountdown -= chunkSamples;
                        if (bassCountdown <= 0) {
                            double bpm = bossMode ? 150 : 96;
                            bassCountdown += SAMPLE_RATE * (60.0 / bpm) / 2.0;
                            short[] note = bassPattern[bassIdx % bassPatternLength];
                            bassIdx++;
                            synchronized (active) {
                                if (active.size() < 32) {
                                    active.add(new ActiveSound(note, 0.5f));
                                }
                            }
                        }
                    }

                    for (int i = 0; i < chunkSamples; i++) {
                        int val = Math.max(-32767, Math.min(32767, mix[i]));
                        buf[i * 2] = (byte) (val & 0xff);
                        buf[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
                    }
                    line.write(buf, 0, buf.length);
                }
            } catch (Throwable ignored) {
                available = false;
            }
        }, "SoundMixer");
        t.setDaemon(true);
        t.start();
    }

    private void generateAll() {
        Random r = new Random(42);
        cache.put(SoundType.SHOOT, synthShoot(r, 240, 1400, 0.11, 26000));
        cache.put(SoundType.DOUBLE_SHOT, synthShoot(r, 120, 900, 0.18, 30000));
        cache.put(SoundType.HIT, synthToneSweep(280, 110, 0.06, 0.45, true));
        cache.put(SoundType.EXPLOSION, synthExplosion(r, 0.42));
        cache.put(SoundType.DASH, synthToneSweep(260, 880, 0.14, 0.5, false));
        cache.put(SoundType.HEAL, synthArpeggio(new double[]{523.25, 659.25, 783.99}, 0.075, 0.45));
        cache.put(SoundType.POWERUP, synthArpeggio(new double[]{440, 554.37, 659.25, 880}, 0.06, 0.5));
        cache.put(SoundType.OIL_BREAK, synthOilBreak(r));
        cache.put(SoundType.BOSS_SPAWN, synthToneSweep(160, 75, 0.65, 0.75, true));
        cache.put(SoundType.BOSS_DASH, synthToneSweep(140, 420, 0.28, 0.6, true));
        cache.put(SoundType.PLAYER_HURT, synthToneSweep(190, 65, 0.18, 0.65, true));
        cache.put(SoundType.VICTORY, synthArpeggio(new double[]{523.25, 659.25, 783.99, 1046.5}, 0.11, 0.6));
        cache.put(SoundType.ROCKET, synthRocket(r));
        cache.put(SoundType.ULTIMATE, synthArpeggio(new double[]{392, 523.25, 659.25, 783.99, 1046.5}, 0.08, 0.55));
        cache.put(SoundType.RELOAD, synthArpeggio(new double[]{330, 440}, 0.05, 0.35));

        // Басовая линия: A1-A1-C2-G1 / A1-A1-D2-C2 (частоты в Гц)
        double[] notes = {55.0, 55.0, 65.41, 49.0, 55.0, 55.0, 73.42, 65.41};
        bassPattern = new short[notes.length][];
        for (int i = 0; i < notes.length; i++) {
            bassPattern[i] = synthBass(notes[i], 0.16);
        }
        bassPatternLength = bassPattern.length;
    }

    private short[] synthShoot(Random r, double fStart, double fDrop, double dur, int amp) {
        int n = (int) (SAMPLE_RATE * dur);
        short[] s = new short[n];
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double env = Math.exp(-t * (3.6 / dur) / 10.0);
            double punch = Math.sin(2 * Math.PI * (fStart - t * fDrop) * t);
            double noise = (r.nextDouble() * 2 - 1);
            s[i] = (short) ((punch * 0.55 + noise * 0.45) * env * amp);
        }
        return s;
    }

    private short[] synthExplosion(Random r, double dur) {
        int n = (int) (SAMPLE_RATE * dur);
        short[] s = new short[n];
        double lp = 0;
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double env = Math.exp(-t * 7.5);
            double noise = r.nextDouble() * 2 - 1;
            lp = lp * 0.85 + noise * 0.15;
            double sub = Math.sin(2 * Math.PI * (90 - t * 65) * t);
            s[i] = (short) ((lp * 0.8 + sub * 0.5) * env * 28000);
        }
        return s;
    }

    private short[] synthOilBreak(Random r) {
        int n = (int) (SAMPLE_RATE * 0.22);
        short[] s = new short[n];
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double env = Math.exp(-t * 16.0);
            double clink = Math.sin(2 * Math.PI * 1950 * t) * Math.exp(-t * 35.0);
            double splash = (r.nextDouble() * 2 - 1) * env;
            s[i] = (short) ((clink * 0.5 + splash * 0.55) * 24000);
        }
        return s;
    }

    private short[] synthRocket(Random r) {
        int n = (int) (SAMPLE_RATE * 0.3);
        short[] s = new short[n];
        double lp = 0;
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double noise = r.nextDouble() * 2 - 1;
            lp = lp * 0.9 + noise * 0.1;
            double hiss = Math.sin(2 * Math.PI * (300 + t * 900) * t) * 0.3;
            double env = Math.min(1.0, t * 20) * (1.0 - t / 0.3);
            s[i] = (short) ((lp * 0.7 + hiss * 0.5) * env * 22000);
        }
        return s;
    }

    private short[] synthToneSweep(double fStart, double fEnd, double dur, double amp, boolean squareMix) {
        int n = (int) (SAMPLE_RATE * dur);
        short[] s = new short[n];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double frac = i / (double) n;
            double freq = fStart + (fEnd - fStart) * frac;
            phase += 2 * Math.PI * freq / SAMPLE_RATE;
            double env = Math.sin(Math.PI * Math.min(1.0, frac * 10)) * (1.0 - frac);
            double wave = Math.sin(phase);
            if (squareMix) wave = wave * 0.65 + Math.signum(wave) * 0.35;
            s[i] = (short) (wave * env * amp * 28000);
        }
        return s;
    }

    private short[] synthArpeggio(double[] freqs, double noteDur, double amp) {
        int perNote = (int) (SAMPLE_RATE * noteDur);
        short[] s = new short[perNote * freqs.length];
        for (int idx = 0; idx < freqs.length; idx++) {
            double freq = freqs[idx];
            for (int i = 0; i < perNote; i++) {
                double frac = i / (double) perNote;
                double env = Math.sin(Math.PI * Math.min(1.0, frac * 8)) * (1.0 - frac * 0.7);
                double wave = Math.sin(2 * Math.PI * freq * (i / SAMPLE_RATE));
                s[idx * perNote + i] = (short) (wave * env * amp * 26000);
            }
        }
        return s;
    }

    /** 8-битная басовая нота: синус + пила с быстрым затуханием. */
    private short[] synthBass(double freq, double dur) {
        int n = (int) (SAMPLE_RATE * dur);
        short[] s = new short[n];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            phase += 2 * Math.PI * freq / SAMPLE_RATE;
            double env = Math.exp(-t * 9.0);
            double saw = 2.0 * ((phase / (2 * Math.PI)) % 1.0) - 1.0;
            double wave = 0.6 * Math.sin(phase) + 0.4 * saw;
            s[i] = (short) (wave * env * 18000);
        }
        return s;
    }
}
