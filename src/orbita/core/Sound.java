package orbita.core;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.util.Random;

/**
 * Небольшой процедурный звуковой движок без внешних ассетов.
 * Все ошибки аудиоустройства подавляются: игра должна работать и без звука.
 */
public final class Sound {
    private static final AudioFormat FORMAT = new AudioFormat(44_100f, 16, 1, true, false);
    private static final Object ENGINE_LOCK = new Object();
    private static final Random RANDOM = new Random(1701);

    private static volatile boolean enabled = true;
    private static volatile float volume = 0.35f;
    private static int mode = 1;
    private static volatile boolean failed;
    private static volatile float engineTarget;
    private static volatile boolean engineRunning;
    private static SourceDataLine engineLine;
    private static Thread engineThread;

    private Sound() {
    }

    public static boolean enabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
        if (!value) engineTarget = 0;
    }

    public static void toggle() {
        setEnabled(!enabled);
    }

    public static void cycle() {
        mode = (mode + 1) % 3;
        enabled = mode > 0;
        volume = mode == 2 ? 0.9f : 0.35f;
        if (!enabled) engineTarget = 0;
    }

    public static String label() {
        return mode == 0 ? "ЗВУК ВЫКЛ" : mode == 2 ? "ЗВУК ГРОМКО" : "ЗВУК ТИХО";
    }

    public static void setVolume(float value) {
        volume = Math.max(0, Math.min(1, value));
    }

    public static void click() {
        if (!ready()) return;
        playTone(720, 0.045, 0.22);
    }

    public static void stage() {
        if (!ready()) return;
        playNoise(0.24, 0.42, 0.08);
    }

    public static void alert() {
        if (!ready()) return;
        playTone(240, 0.14, 0.45);
        playTone(180, 0.18, 0.40);
    }

    public static void landing() {
        if (!ready()) return;
        playTone(95, 0.22, 0.55);
        playNoise(0.18, 0.28, 0.03);
    }

    public static void setEngine(double throttle) {
        if (!enabled) {
            engineTarget = 0;
            return;
        }
        engineTarget = (float) Math.max(0, Math.min(1, throttle)) * 0.34f;
        if (engineTarget > 0.002f) startEngine();
    }

    public static void stopEngine() {
        engineTarget = 0;
    }

    private static boolean ready() {
        return enabled && !failed;
    }

    private static void startEngine() {
        synchronized (ENGINE_LOCK) {
            if (engineRunning) return;
            try {
                engineLine = AudioSystem.getSourceDataLine(FORMAT);
                engineLine.open(FORMAT, 4096);
                engineLine.start();
                engineRunning = true;
                engineThread = new Thread(Sound::engineLoop, "orbita-engine-audio");
                engineThread.setDaemon(true);
                engineThread.start();
            } catch (Exception e) {
                failed = true;
                engineRunning = false;
            }
        }
    }

    private static void engineLoop() {
        byte[] buffer = new byte[1024];
        double low = 0;
        while (engineRunning) {
            float target = engineTarget;
            if (target <= 0.001f) {
                silence(buffer);
            } else {
                for (int i = 0; i < buffer.length / 2; i++) {
                    low += (RANDOM.nextDouble() * 2 - 1 - low) * 0.035;
                    double hum = Math.sin(i * 0.018) * 0.28 + Math.sin(i * 0.047) * 0.12;
                    double value = (low * 0.75 + hum * 0.25) * target * volume;
                    short s = (short) (Math.max(-1, Math.min(1, value)) * 32_000);
                    buffer[i * 2] = (byte) (s & 0xff);
                    buffer[i * 2 + 1] = (byte) ((s >> 8) & 0xff);
                }
            }
            try {
                engineLine.write(buffer, 0, buffer.length);
            } catch (Exception e) {
                break;
            }
        }
    }

    private static void playTone(double hz, double seconds, double amplitude) {
        int samples = Math.max(1, (int) (FORMAT.getSampleRate() * seconds));
        byte[] data = new byte[samples * 2];
        double gain = Math.min(1, amplitude * volume * 2.4);
        for (int i = 0; i < samples; i++) {
            double fade = Math.min(1, Math.min(i / 120.0, (samples - i) / 240.0));
            double value = Math.sin(2 * Math.PI * hz * i / FORMAT.getSampleRate()) * gain * fade;
            short s = (short) (value * 28_000);
            data[i * 2] = (byte) (s & 0xff);
            data[i * 2 + 1] = (byte) ((s >> 8) & 0xff);
        }
        playBuffer(data);
    }

    private static void playNoise(double seconds, double amplitude, double smoothing) {
        int samples = Math.max(1, (int) (FORMAT.getSampleRate() * seconds));
        byte[] data = new byte[samples * 2];
        double low = 0;
        double gain = Math.min(1, amplitude * volume * 2.4);
        for (int i = 0; i < samples; i++) {
            low += (RANDOM.nextDouble() * 2 - 1 - low) * Math.max(0.01, smoothing);
            double fade = Math.min(1, Math.min(i / 120.0, (samples - i) / 240.0));
            double value = low * gain * fade;
            short s = (short) (Math.max(-1, Math.min(1, value)) * 30_000);
            data[i * 2] = (byte) (s & 0xff);
            data[i * 2 + 1] = (byte) ((s >> 8) & 0xff);
        }
        playBuffer(data);
    }

    private static void silence(byte[] buffer) {
        for (int i = 0; i < buffer.length; i++) buffer[i] = 0;
    }

    private static void playBuffer(byte[] data) {
        if (!ready()) return;
        Thread t = new Thread(() -> {
            try (SourceDataLine line = AudioSystem.getSourceDataLine(FORMAT)) {
                line.open(FORMAT, data.length);
                line.start();
                line.write(data, 0, data.length);
                line.drain();
            } catch (Exception e) {
                failed = true;
            }
        }, "orbita-audio");
        t.setDaemon(true);
        t.start();
    }

    public static void shutdown() {
        engineRunning = false;
        engineTarget = 0;
        synchronized (ENGINE_LOCK) {
            if (engineLine != null) {
                try {
                    engineLine.stop();
                    engineLine.close();
                } catch (Exception ignored) {
                }
                engineLine = null;
            }
        }
    }
}
